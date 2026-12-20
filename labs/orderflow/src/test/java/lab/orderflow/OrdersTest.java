package lab.orderflow;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.http.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@AutoConfigureObservability
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrdersTest {
    @Container static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("ORDERFLOW_OPERATOR_PASSWORD", () -> OP);
        r.add("ORDERFLOW_READER_PASSWORD", () -> READER);
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }
    static final String OP = "operator-test-password";
    static final String READER = "reader-test-password";
    @Autowired JdbcTemplate db;
    @Autowired OutboxConsumer consumer;
    @Autowired org.springframework.transaction.PlatformTransactionManager tx;
    @Autowired TestRestTemplate http;
    @BeforeEach void reset() {
        db.update("DELETE FROM order_projection");
        db.update("DELETE FROM order_outbox");
        db.update("DELETE FROM orders");
        db.update("UPDATE inventory SET available=10 WHERE sku='demo'");
    }
    int put(UUID id,int qty) {
        return http.withBasicAuth("operator",OP).exchange("/orders/"+id,HttpMethod.PUT,new HttpEntity<>(new OrderRequest("demo",qty)),String.class).getStatusCode().value();
    }
    int stock() { return db.queryForObject("SELECT available FROM inventory WHERE sku='demo'",Integer.class); }
    int count() { return db.queryForObject("SELECT count(*) FROM orders",Integer.class); }
    @Test void replayAndConflict() {
        UUID id=UUID.randomUUID();
        assertEquals(200,put(id,3)); assertEquals(200,put(id,3));
        assertEquals(409,put(id,4)); assertEquals(7,stock()); assertEquals(1,count());
    }
    @Test void rollbackAndRetry() {
        UUID id=UUID.randomUUID();
        assertEquals(409,put(id,11)); assertEquals(0,count()); assertEquals(10,stock());
        assertEquals(200,put(id,2)); assertEquals(8,stock());
    }
    @Test void invalidQuantity() {
        assertEquals(400,put(UUID.randomUUID(),0)); assertEquals(0,count()); assertEquals(10,stock());
    }
    List<Integer> race(List<UUID> ids,int qty) throws Exception {
        try(var pool=Executors.newVirtualThreadPerTaskExecutor()) {
            var gate=new CountDownLatch(1);
            var futures=new ArrayList<Future<Integer>>();
            for(UUID id:ids) futures.add(pool.submit(()->{gate.await();return put(id,qty);}));
            gate.countDown();
            var results=new ArrayList<Integer>();
            for(var f:futures) results.add(f.get(30,TimeUnit.SECONDS));
            return results;
        }
    }
    @Test void concurrentOversell() throws Exception {
        var ids=java.util.stream.IntStream.range(0,8).mapToObj(i->UUID.randomUUID()).toList();
        var results=race(ids,3);
        assertEquals(3,Collections.frequency(results,200));
        assertEquals(5,Collections.frequency(results,409));
        assertEquals(1,stock()); assertEquals(3,count());
    }
    @Test void concurrentReplay() throws Exception {
        var results=race(Collections.nCopies(8,UUID.randomUUID()),3);
        assertEquals(8,Collections.frequency(results,200));
        assertEquals(7,stock()); assertEquals(1,count());
    }
    int cancel(UUID id) {
        return http.withBasicAuth("operator",OP).exchange("/orders/"+id+"/cancellation",HttpMethod.PUT,HttpEntity.EMPTY,String.class).getStatusCode().value();
    }
    @Test void cancellationReplayDoesNotRestockTwice() {
        UUID id=UUID.randomUUID();
        assertEquals(200,put(id,3));
        assertEquals(200,cancel(id)); assertEquals(200,cancel(id));
        assertEquals(10,stock()); assertEquals(1,count());
        assertEquals(200,put(id,3)); assertEquals(10,stock());
        assertEquals("CANCELLED",db.queryForObject("SELECT status FROM orders WHERE id=?",String.class,id));
    }
    @Test void unknownCancellation() {
        assertEquals(404,cancel(UUID.randomUUID())); assertEquals(10,stock());
    }
    @Test void concurrentCancellation() throws Exception {
        UUID id=UUID.randomUUID(); assertEquals(200,put(id,3));
        try(var pool=Executors.newVirtualThreadPerTaskExecutor()) {
            var gate=new CountDownLatch(1);
            var futures=new ArrayList<Future<Integer>>();
            for(int i=0;i<8;i++) futures.add(pool.submit(()->{gate.await();return cancel(id);}));
            gate.countDown();
            for(var f:futures) assertEquals(200,f.get(30,TimeUnit.SECONDS));
        }
        assertEquals(10,stock()); assertEquals(1,count());
    }
    @Test void anonymousAndWrongPasswordCannotWrite() {
        UUID id=UUID.randomUUID();
        var body=new HttpEntity<>(new OrderRequest("demo",3));
        assertEquals(401,http.exchange("/orders/"+id,HttpMethod.PUT,body,String.class).getStatusCode().value());
        assertEquals(401,http.withBasicAuth("operator","wrong").exchange("/orders/"+id,HttpMethod.PUT,body,String.class).getStatusCode().value());
        assertEquals(10,stock()); assertEquals(0,count());
    }
    @Test void readerCanReadButCannotPlaceOrCancel() {
        UUID id=UUID.randomUUID(); assertEquals(200,put(id,3));
        var reader=http.withBasicAuth("reader",READER);
        var response=reader.getForEntity("/orders/"+id,Order.class);
        assertEquals(200,response.getStatusCode().value());
        assertEquals(new Order(id,"demo",3,"PLACED"),response.getBody());
        assertEquals(403,reader.exchange("/orders/"+UUID.randomUUID(),HttpMethod.PUT,
            new HttpEntity<>(new OrderRequest("demo",1)),String.class).getStatusCode().value());
        assertEquals(403,reader.exchange("/orders/"+id+"/cancellation",HttpMethod.PUT,
            HttpEntity.EMPTY,String.class).getStatusCode().value());
        assertEquals(7,stock()); assertEquals(1,count());
        assertEquals(200,cancel(id));
        assertEquals("CANCELLED",reader.getForObject("/orders/"+id,Order.class).status());
    }
    @Test void readsRequireAuthenticationAndUnknownOrderReturns404() {
        String path="/orders/"+UUID.randomUUID();
        assertEquals(401,http.getForEntity(path,String.class).getStatusCode().value());
        assertEquals(404,http.withBasicAuth("reader",READER).getForEntity(path,String.class).getStatusCode().value());
        assertEquals(404,http.withBasicAuth("operator",OP).getForEntity(path,String.class).getStatusCode().value());
    }

    @Test void operationalEndpointsRequireOperator() {
        for (String path : List.of("/actuator/health", "/actuator/prometheus")) {
            assertEquals(401,http.getForEntity(path,String.class).getStatusCode().value());
            assertEquals(403,http.withBasicAuth("reader",READER).getForEntity(path,String.class).getStatusCode().value());
            assertEquals(200,http.withBasicAuth("operator",OP).getForEntity(path,String.class).getStatusCode().value());
        }
        assertEquals(403,http.withBasicAuth("operator",OP).getForEntity("/actuator/env",String.class).getStatusCode().value());
    }
    @Test void unknownAndDeniedPathsDoNotLeakIntoMetrics() {
        String marker = UUID.randomUUID().toString();
        assertEquals(401,http.getForEntity("/orders/"+marker,String.class).getStatusCode().value());
        assertEquals(403,http.withBasicAuth("operator",OP)
            .getForEntity("/unknown/"+marker,String.class).getStatusCode().value());
        String body=http.withBasicAuth("operator",OP)
            .getForObject("/actuator/prometheus",String.class);
        assertNotNull(body);
        assertFalse(body.contains(marker));
    }
    @Test void metricUriPolicyIsBounded() {
        assertEquals("/orders/{id}",MetricPrivacy.safeUri("/orders/{id}"));
        assertEquals("OTHER",MetricPrivacy.safeUri("/orders/"+UUID.randomUUID()));
        assertEquals("OTHER",MetricPrivacy.safeUri(null));
        assertEquals("OTHER",MetricPrivacy.safeUri("/unknown"));
    }
    @Test void diagnosticsGenerateFreshIdsAndTemplatedMetrics() {
        UUID id=UUID.randomUUID();
        assertEquals(200,put(id,2));
        var client=http.withBasicAuth("reader",READER);
        var headers=new HttpHeaders();
        headers.set("X-Request-ID","untrusted-client-value");
        var first=client.exchange("/orders/"+id,HttpMethod.GET,new HttpEntity<>(headers),String.class);
        var second=client.getForEntity("/orders/"+id,String.class);
        assertEquals(200,first.getStatusCode().value());
        assertEquals(200,second.getStatusCode().value());
        String one=first.getHeaders().getFirst("X-Request-ID");
        String two=second.getHeaders().getFirst("X-Request-ID");
        assertNotNull(one); assertNotNull(two);
        assertEquals(one,UUID.fromString(one).toString());
        assertEquals(two,UUID.fromString(two).toString());
        assertNotEquals(one,two);
        var metrics=http.withBasicAuth("operator",OP).getForEntity("/actuator/prometheus",String.class);
        assertEquals(200,metrics.getStatusCode().value());
        String body=metrics.getBody();
        assertNotNull(body);
        assertTrue(body.lines().anyMatch(line -> line.startsWith("http_server_requests_seconds_count{")
            && line.contains("uri=\"/orders/{id}\"")
            && line.contains("method=\"GET\"")));
        assertFalse(body.contains(id.toString()));
        assertFalse(body.contains(one));
        assertFalse(body.contains("untrusted-client-value"));
    }
    int events() { return db.queryForObject("SELECT count(*) FROM order_outbox",Integer.class); }
    @Test void outboxRollbackAndReplay() {
        UUID id=UUID.randomUUID();
        assertEquals(409,put(id,11)); assertEquals(0,events());
        assertEquals(200,put(id,2)); assertEquals(200,put(id,2));
        assertEquals(200,cancel(id)); assertEquals(200,cancel(id));
        assertEquals(2,events());
        assertEquals(2,consumer.drain(100)); assertEquals(0,consumer.drain(100));
        assertEquals("CANCELLED",db.queryForObject("SELECT status FROM order_projection WHERE order_id=?",String.class,id));
    }
    @Test void consumerRollbackLeavesEventsPending() {
        UUID id=UUID.randomUUID(); assertEquals(200,put(id,2));
        new org.springframework.transaction.support.TransactionTemplate(tx).executeWithoutResult(status -> {
            assertEquals(1,consumer.drain(100));
            status.setRollbackOnly();
        });
        assertEquals(0,db.queryForObject("SELECT count(*) FROM order_projection",Integer.class));
        assertEquals(1,consumer.drain(100));
        assertEquals("PLACED",db.queryForObject("SELECT status FROM order_projection WHERE order_id=?",String.class,id));
    }
    @Test void replayOlderEventCannotRegressProjection() {
        UUID id=UUID.randomUUID(); assertEquals(200,put(id,2)); assertEquals(200,cancel(id));
        assertEquals(2,consumer.drain(100));
        db.update("UPDATE order_outbox SET processed_at=NULL WHERE status='PLACED'");
        assertEquals(1,consumer.drain(100));
        assertEquals("CANCELLED",db.queryForObject("SELECT status FROM order_projection WHERE order_id=?",String.class,id));
    }
}

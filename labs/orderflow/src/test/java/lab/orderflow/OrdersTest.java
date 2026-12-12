package lab.orderflow;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrdersTest {
    @Container static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }
    @Autowired JdbcTemplate db;
    @Autowired TestRestTemplate http;
    @BeforeEach void reset() {
        db.update("DELETE FROM orders");
        db.update("UPDATE inventory SET available=10 WHERE sku='demo'");
    }
    int put(UUID id,int qty) {
        return http.exchange("/orders/"+id,HttpMethod.PUT,new HttpEntity<>(new OrderRequest("demo",qty)),String.class).getStatusCode().value();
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
        return http.exchange("/orders/"+id+"/cancellation",HttpMethod.PUT,HttpEntity.EMPTY,String.class).getStatusCode().value();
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
}

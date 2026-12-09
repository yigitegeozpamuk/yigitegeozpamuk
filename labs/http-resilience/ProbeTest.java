import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.time.Duration;
import java.util.concurrent.*;

public class ProbeTest {
    static void expect(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
    public static void main(String[] args) throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var workers = Executors.newCachedThreadPool();
        server.setExecutor(workers);
        server.createContext("/ok", e -> { e.sendResponseHeaders(204,-1); e.close(); });
        server.createContext("/bad", e -> { e.sendResponseHeaders(503,-1); e.close(); });
        server.createContext("/slow", e -> {
            entered.countDown();
            try { release.await(5, TimeUnit.SECONDS); e.sendResponseHeaders(204,-1); }
            catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            finally { e.close(); }
        });
        server.start();
        var base = "http://127.0.0.1:" + server.getAddress().getPort();
        var caller = Executors.newSingleThreadExecutor();
        try {
            var p = new Probe(1, Duration.ofSeconds(2));
            expect(Probe.Outcome.HEALTHY,p.check(URI.create(base+"/ok")));
            expect(Probe.Outcome.UNHEALTHY,p.check(URI.create(base+"/bad")));
            var pending = caller.submit(() -> p.check(URI.create(base+"/slow")));
            if (!entered.await(1,TimeUnit.SECONDS)) throw new AssertionError("server not entered");
            expect(Probe.Outcome.SATURATED,p.check(URI.create(base+"/ok")));
            expect(Probe.Outcome.TIMEOUT,pending.get(4,TimeUnit.SECONDS));
            release.countDown();
            expect(Probe.Outcome.HEALTHY,p.check(URI.create(base+"/ok")));
            expect(2L,p.count(Probe.Outcome.HEALTHY));
            expect(1L,p.count(Probe.Outcome.SATURATED));
            expect(1L,p.count(Probe.Outcome.TIMEOUT));
            expect(1L,p.count(Probe.Outcome.UNHEALTHY));
            System.out.println("PASS: HTTP status, saturation, timeout, permit recovery, metrics");
        } finally { release.countDown(); server.stop(0); workers.shutdownNow(); caller.shutdownNow(); }
    }
}

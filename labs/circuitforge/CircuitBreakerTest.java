import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class CircuitBreakerTest {
    interface Checked { void run() throws Exception; }
    static void check(boolean value) { if (!value) throw new AssertionError(); }
    static void expect(Class<? extends Exception> type, Checked action) throws Exception {
        try { action.run(); } catch (Exception e) {
            if (type.isInstance(e)) return;
            throw e;
        }
        throw new AssertionError("Expected " + type);
    }
    static CircuitBreaker breaker(AtomicLong time) {
        return new CircuitBreaker(2, Duration.ofNanos(10), time::get);
    }
    static void fail(CircuitBreaker b) throws Exception {
        expect(IllegalStateException.class, () -> b.call(() -> { throw new IllegalStateException(); }));
    }
    static void open(CircuitBreaker b) throws Exception { fail(b); fail(b); }
    static void threshold() throws Exception {
        var b = breaker(new AtomicLong());
        fail(b); check(b.state() == CircuitBreaker.State.CLOSED);
        fail(b); check(b.state() == CircuitBreaker.State.OPEN);
        expect(CircuitBreaker.Rejected.class, () -> b.call(() -> { throw new AssertionError(); }));
    }
    static void reset() throws Exception {
        var b = breaker(new AtomicLong());
        fail(b); check(b.call(() -> 7) == 7); fail(b);
        check(b.state() == CircuitBreaker.State.CLOSED);
    }
    static void recovery() throws Exception {
        var t = new AtomicLong(); var b = breaker(t); open(b);
        t.set(9); expect(CircuitBreaker.Rejected.class, () -> b.call(() -> 1));
        t.set(10); check(b.call(() -> 1) == 1);
        check(b.state() == CircuitBreaker.State.CLOSED);
    }
    static void failedProbe() throws Exception {
        var t = new AtomicLong(); var b = breaker(t); open(b);
        t.set(10); fail(b);
        t.set(19); expect(CircuitBreaker.Rejected.class, () -> b.call(() -> 1));
        t.set(20); check(b.call(() -> 2) == 2);
    }
    static void singleProbe() throws Exception {
        var t = new AtomicLong(); var b = breaker(t); open(b); t.set(10);
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        var pool = Executors.newSingleThreadExecutor();
        try {
            var f = pool.submit(() -> b.call(() -> {
                entered.countDown();
                check(release.await(3, TimeUnit.SECONDS)); return 3;
            }));
            check(entered.await(3, TimeUnit.SECONDS));
            check(b.state() == CircuitBreaker.State.HALF_OPEN);
            expect(CircuitBreaker.Rejected.class, () -> b.call(() -> 4));
            release.countDown(); check(f.get(3, TimeUnit.SECONDS) == 3);
        } finally { release.countDown(); pool.shutdownNow(); }
    }
    static void staleCompletion() throws Exception {
        var b = breaker(new AtomicLong());
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        var pool = Executors.newSingleThreadExecutor();
        try {
            var f = pool.submit(() -> b.call(() -> {
                entered.countDown(); check(release.await(3, TimeUnit.SECONDS)); return 1;
            }));
            check(entered.await(3, TimeUnit.SECONDS)); open(b);
            release.countDown(); f.get(3, TimeUnit.SECONDS);
            check(b.state() == CircuitBreaker.State.OPEN);
        } finally { release.countDown(); pool.shutdownNow(); }
    }
    public static void main(String[] args) throws Exception {
        Checked[] tests = {CircuitBreakerTest::threshold, CircuitBreakerTest::reset,
            CircuitBreakerTest::recovery, CircuitBreakerTest::failedProbe,
            CircuitBreakerTest::singleProbe, CircuitBreakerTest::staleCompletion};
        for (var test : tests) test.run();
        System.out.println("6 tests passed");
    }
}

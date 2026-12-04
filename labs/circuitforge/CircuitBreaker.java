import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.LongSupplier;

public final class CircuitBreaker {
    public enum State { CLOSED, OPEN, HALF_OPEN }
    public static final class Rejected extends Exception {
        public Rejected() { super("Circuit unavailable"); }
    }
    private final int threshold;
    private final long cooldown;
    private final LongSupplier clock;
    private State state = State.CLOSED;
    private int failures;
    private long openedAt, generation;
    public CircuitBreaker(int threshold, Duration cooldown, LongSupplier clock) {
        if (threshold < 1 || cooldown.isNegative() || cooldown.isZero())
            throw new IllegalArgumentException("Positive threshold and cooldown required");
        this.threshold = threshold;
        this.cooldown = cooldown.toNanos();
        this.clock = Objects.requireNonNull(clock);
    }
    public synchronized State state() { return state; }
    private synchronized long admit() throws Rejected {
        if (state == State.HALF_OPEN) throw new Rejected();
        if (state == State.OPEN) {
            if (clock.getAsLong() - openedAt < cooldown) throw new Rejected();
            state = State.HALF_OPEN;
            generation++;
        }
        return generation;
    }
    private synchronized void finish(long ticket, boolean success) {
        if (ticket != generation) return;
        if (success) {
            failures = 0;
            if (state == State.HALF_OPEN) {
                state = State.CLOSED;
                generation++;
            }
        } else if (state == State.HALF_OPEN || ++failures >= threshold) {
            state = State.OPEN;
            openedAt = clock.getAsLong();
            generation++;
        }
    }
    public <T> T call(Callable<T> action) throws Exception {
        Objects.requireNonNull(action);
        long ticket = admit();
        boolean success = false;
        try {
            T result = action.call();
            success = true;
            return result;
        } finally {
            finish(ticket, success);
        }
    }
    public static void main(String[] args) throws Exception {
        var breaker = new CircuitBreaker(2, Duration.ofSeconds(1), System::nanoTime);
        System.out.println(breaker.call(() -> "Service response"));
        for (int i = 0; i < 3; i++) {
            try { breaker.call(() -> { throw new IllegalStateException("Downstream failure"); }); }
            catch (Exception e) { System.out.println(breaker.state() + ": " + e.getMessage()); }
        }
    }
}

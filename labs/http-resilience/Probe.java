import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.LongAdder;

public final class Probe {
    public enum Outcome { HEALTHY, UNHEALTHY, TIMEOUT, IO_ERROR, SATURATED }
    private final HttpClient client;
    private final Semaphore slots;
    private final Duration timeout;
    private final LongAdder[] counts = new LongAdder[Outcome.values().length];
    public Probe(int concurrency, Duration timeout) {
        if (concurrency < 1 || timeout.isZero() || timeout.isNegative()) throw new IllegalArgumentException();
        this.timeout = timeout;
        slots = new Semaphore(concurrency);
        client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NEVER).build();
        for (int i=0;i<counts.length;i++) counts[i]=new LongAdder();
    }
    private Outcome record(Outcome outcome) { counts[outcome.ordinal()].increment(); return outcome; }
    public long count(Outcome outcome) { return counts[outcome.ordinal()].sum(); }
    public Outcome check(URI uri) throws InterruptedException {
        var request = HttpRequest.newBuilder(uri).timeout(timeout).method("HEAD", HttpRequest.BodyPublishers.noBody()).build();
        if (!slots.tryAcquire()) return record(Outcome.SATURATED);
        try {
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            return record(status >= 200 && status < 300 ? Outcome.HEALTHY : Outcome.UNHEALTHY);
        } catch (HttpTimeoutException e) { return record(Outcome.TIMEOUT); }
        catch (java.io.IOException e) { return record(Outcome.IO_ERROR); }
        finally { slots.release(); }
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: java Probe <http-url>");
        System.out.println(new Probe(4, Duration.ofSeconds(2)).check(URI.create(args[0])));
    }
}

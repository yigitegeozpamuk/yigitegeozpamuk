package lab.orderflow;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MetricPrivacyTest {
    @Test void boundsClientAndServerUrisBeforeRegistration() {
        var registry = new SimpleMeterRegistry();
        try {
            registry.config().meterFilter(new MetricPrivacy().boundedHttpUris());
            for (String name : new String[]{"http.client.requests", "http.server.requests", "security.requests"}) {
                for (int i = 0; i < 100; i++)
                    registry.counter(name, "uri", "/orders/" + i, "method", "GET").increment();
                assertEquals(1, registry.find(name).meters().size());
                assertEquals(100.0, registry.get(name).tag("uri", "OTHER").counter().count());
                registry.counter(name, "uri", "/orders/{id}", "method", "GET").increment();
                assertEquals(2, registry.find(name).meters().size());
                assertEquals(1.0, registry.get(name).tag("uri", "/orders/{id}").counter().count());
            }
            registry.counter("business.events", "status", "PLACED").increment();
            assertEquals(1.0, registry.get("business.events").tag("status", "PLACED").counter().count());
        } finally {
            registry.close();
        }
    }
}

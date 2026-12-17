package lab.orderflow;

import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
class MetricPrivacy {
    private static final Set<String> ROUTES = Set.of(
        "/orders/{id}", "/orders/{id}/cancellation",
        "/actuator/health", "/actuator/prometheus", "/error",
        "UNKNOWN", "NOT_FOUND", "REDIRECTION", "root");

    static String safeUri(String uri) {
        return uri != null && ROUTES.contains(uri) ? uri : "OTHER";
    }

    @Bean
    MeterFilter boundedHttpUris() {
        return MeterFilter.forMeters(
            id -> id.getName().equals("http.server.requests"),
            MeterFilter.replaceTagValues("uri", MetricPrivacy::safeUri));
    }
}

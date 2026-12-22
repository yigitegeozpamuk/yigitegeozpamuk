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
        return new MeterFilter() {
            @Override
            public io.micrometer.core.instrument.Meter.Id map(io.micrometer.core.instrument.Meter.Id id) {
                // Client and security instrumentation may also register URI tags.
                if (id.getTag("uri") == null) return id;
                return id.replaceTags(id.getTags().stream()
                    .map(tag -> tag.getKey().equals("uri")
                        ? io.micrometer.core.instrument.Tag.of("uri", safeUri(tag.getValue()))
                        : tag).toList());
            }
        };
    }
}

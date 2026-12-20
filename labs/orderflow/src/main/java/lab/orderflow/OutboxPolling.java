package lab.orderflow;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name="orderflow.outbox.enabled", havingValue="true")
class OutboxPolling {
    private final OutboxConsumer consumer;
    OutboxPolling(OutboxConsumer consumer) { this.consumer = consumer; }

    @Scheduled(fixedDelay = 1000)
    void poll() { consumer.drain(100); }
}

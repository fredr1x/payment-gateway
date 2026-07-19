package pp.accountservice.observability;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pp.accountservice.repository.OutboxEventRepository;

@Component
@RequiredArgsConstructor
public class OutboxMetrics {

    public OutboxMetrics(MeterRegistry registry, OutboxEventRepository outboxEventRepository) {
        Gauge.builder("outbox.unpublished.count", outboxEventRepository,
                        OutboxEventRepository::countByPublishedFalse)
                .register(registry);
    }
}

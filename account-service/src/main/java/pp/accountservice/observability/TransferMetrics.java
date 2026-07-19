package pp.accountservice.observability;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransferMetrics {

    private final MeterRegistry registry;

    public void recordDuplicateDetected(String consumerName) {
        registry.counter("events.duplicate.detected", "consumer", consumerName).increment();
    }
}

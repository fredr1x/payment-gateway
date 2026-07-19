package pp.paymentservice.observability;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class TransferMetrics {

    private final MeterRegistry registry;

    public void recordCompleted() {
        registry.counter("transfers.total", "status", "completed").increment();
    }

    public void recordFailed(String reason) {
        registry.counter("transfers.total", "status", "failed", "reason", reason).increment();
    }

    public void recordDuration(Instant startedAt) {
        Duration duration = Duration.between(startedAt, Instant.now());
        registry.timer("transfer.duration").record(duration);
    }

    public void recordCompensationTriggered(String reason) {
        registry.counter("saga.compensation.triggered", "reason", reason).increment();
    }

    public void recordDuplicateDetected(String consumerName) {
        registry.counter("events.duplicate.detected", "consumer", consumerName).increment();
    }
}

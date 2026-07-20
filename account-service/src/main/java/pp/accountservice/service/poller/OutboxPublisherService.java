package pp.accountservice.service.poller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.accountservice.entities.OutboxEvent;
import pp.accountservice.repository.OutboxEventRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class OutboxPublisherService {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 200)
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepository
                .findTop500ByPublishedFalseOrderByCreatedAtAsc();

        List<CompletableFuture<org.springframework.kafka.support.SendResult<String, String>>> futures = new ArrayList<>();
        for (OutboxEvent event : pendingEvents) {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(
                    event.getEventType(), event.getEventId().toString(), event.getPayload());
            futures.add(future.whenComplete((result, ex) -> {
                if (ex == null) {
                    markAsPublished(event);
                } else {
                    markAsRetry(event, ex);
                }
            }));
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private void markAsPublished(OutboxEvent event) {
        event.setPublished(true);
        event.setPublishedAt(Instant.now());
        outboxEventRepository.save(event);
    }

    private void markAsRetry(OutboxEvent event, Throwable e) {
        event.setRetryCount(event.getRetryCount() + 1);
        outboxEventRepository.save(event);
        log.error("Failed to publish event {} (attempt {})",
                event.getId(), event.getRetryCount(), e);
    }
}

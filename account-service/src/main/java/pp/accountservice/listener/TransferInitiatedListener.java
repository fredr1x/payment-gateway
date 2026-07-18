package pp.accountservice.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pp.TransferInitiatedEvent;
import pp.accountservice.entities.ProcessedEvent;
import pp.accountservice.entities.ProcessedEventId;
import pp.accountservice.repository.ProcessedEventRepository;
import pp.accountservice.service.AccountService;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransferInitiatedListener {

    private static final String CONSUMER_NAME = "account-service.transfer-initiated-listener";

    private final AccountService accountService;
    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    @KafkaListener(topics = "transfer.initiated", groupId = "account-service")
    public void listen(String message, Acknowledgment ack) {
        try {
            var event = objectMapper.readValue(message, TransferInitiatedEvent.class);
            log.info("Received transfer initiated event: {}", event);

            var processedEventId = buildProcessedEventId(event.eventId());

            if (processedEventRepository.existsById(processedEventId)) {
                log.info("Skipping already handled transfer initiated event: {}", processedEventId);
                ack.acknowledge();
                return;
            }

            accountService.reserveFunds(event);
            processedEventRepository.save(buildProcessedEvent(processedEventId));
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to handle transfer.initiated event: {}", message, e);
            throw new RuntimeException(e);
        }
    }

    private ProcessedEvent buildProcessedEvent(ProcessedEventId eventId) {
        return ProcessedEvent.builder()
                .id(eventId)
                .processedAt(Instant.now())
                .build();
    }

    private ProcessedEventId buildProcessedEventId(UUID eventId) {
        return ProcessedEventId.builder()
                .eventId(eventId)
                .consumerName(CONSUMER_NAME)
                .build();
    }
}

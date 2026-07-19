package pp.accountservice.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pp.CreditRequestedEvent;
import pp.accountservice.observability.TransferMetrics;
import pp.accountservice.repository.ProcessedEventRepository;
import pp.accountservice.service.AccountService;
import pp.accountservice.utils.ListenerUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditRequestedListener {

    private static final String CONSUMER_NAME = "account-service.credit-requested-listener";

    private final AccountService accountService;
    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEventRepository;
    private final TransferMetrics transferMetrics;

    @Transactional
    @KafkaListener(topics = "credit.requested", groupId = "account-service")
    public void listen(String message, Acknowledgment ack) {
        log.info("Raw message: {}", message);
        try {
            var event = objectMapper.readValue(message, CreditRequestedEvent.class);

            log.info("Received credit.requested event: {}", event);
            var processedEventId = ListenerUtils.buildProcessedEventId(event.eventId(), CONSUMER_NAME);

            if (processedEventRepository.existsById(processedEventId)) {
                log.info("Skipping already handled credit.requested event: {}", processedEventId);
                transferMetrics.recordDuplicateDetected(CONSUMER_NAME);
                ack.acknowledge();
                return;
            }

            accountService.creditFunds(event.transferId());
            processedEventRepository.save(ListenerUtils.buildProcessedEvent(processedEventId));
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to handle credit.requested event: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}

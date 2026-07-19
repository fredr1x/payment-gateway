package pp.paymentservice.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pp.CreditFailedEvent;
import pp.EventType;
import pp.paymentservice.enums.TransferStatus;
import pp.paymentservice.observability.TransferMetrics;
import pp.paymentservice.repository.ProcessedEventRepository;
import pp.paymentservice.service.TransferService;
import pp.paymentservice.utils.ListenerUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditFailedListener {

    private static final String CONSUMER_NAME = "payment-service.credit-failed-listener";

    private final ObjectMapper objectMapper;
    private final TransferService transferService;
    private final ProcessedEventRepository processedEventRepository;
    private final TransferMetrics transferMetrics;

    @Transactional
    @KafkaListener(topics = "credit.failed", groupId = "payment-service")
    public void listen(String message, Acknowledgment ack) {
        log.info("Raw message: {}", message);
        try {
            var event = objectMapper.readValue(message, CreditFailedEvent.class);
            log.info("Received credit.failed event: {}", event);

            var processedEventId = ListenerUtils.buildProcessedEventId(event.eventId(), CONSUMER_NAME);

            if (processedEventRepository.existsById(processedEventId)) {
                log.info("Skipping already handled credit.failed event: {}", processedEventId);
                transferMetrics.recordDuplicateDetected(CONSUMER_NAME);
                ack.acknowledge();
                return;
            }

            transferService.updateStatus(event.transferId(), TransferStatus.FAILED, EventType.CREDIT_FAILED);
            processedEventRepository.save(ListenerUtils.buildProcessedEvent(processedEventId));
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to handle credit.failed event: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}

package pp.paymentservice.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pp.EventType;
import pp.FundsCreditedEvent;
import pp.paymentservice.enums.TransferStatus;
import pp.paymentservice.observability.TransferMetrics;
import pp.paymentservice.repository.ProcessedEventRepository;
import pp.paymentservice.service.TransferService;
import pp.paymentservice.utils.ListenerUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class FundsCreditedListener {

    private static final String CONSUMER_NAME = "payment-service.funds-credited-listener";

    private final TransferService transferService;
    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEventRepository;
    private final TransferMetrics transferMetrics;

    @Transactional
    @KafkaListener(topics = "funds.credited", groupId = "payment-service")
    public void listen(String message, Acknowledgment ack) {
        log.info("Raw message: {}", message);
        try {
            var event = objectMapper.readValue(message, FundsCreditedEvent.class);
            log.info("Received funds.credited event: {}", event);

            var processedEventId = ListenerUtils.buildProcessedEventId(event.eventId(), CONSUMER_NAME);

            if (processedEventRepository.existsById(processedEventId)) {
                log.info("Skipping already handled funds.credited event: {}", processedEventId);
                transferMetrics.recordDuplicateDetected(CONSUMER_NAME);
                ack.acknowledge();
                return;
            }

            transferService.updateStatus(event.transferId(), TransferStatus.COMPLETED, EventType.TRANSFER_COMPLETED);
            processedEventRepository.save(ListenerUtils.buildProcessedEvent(processedEventId));
            ack.acknowledge();

        } catch (Exception e) {
            log.error("Failed to handle funds.credited event: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}

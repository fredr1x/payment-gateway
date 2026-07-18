package pp.accountservice.utils;

import lombok.experimental.UtilityClass;
import pp.accountservice.entities.ProcessedEvent;
import pp.accountservice.entities.ProcessedEventId;

import java.time.Instant;
import java.util.UUID;

@UtilityClass
public class ListenerUtils {
    public ProcessedEvent buildProcessedEvent(ProcessedEventId eventId) {
        return ProcessedEvent.builder()
                .id(eventId)
                .processedAt(Instant.now())
                .build();
    }

    public ProcessedEventId buildProcessedEventId(UUID eventId, String consumerName) {
        return ProcessedEventId.builder()
                .eventId(eventId)
                .consumerName(consumerName)
                .build();
    }
}

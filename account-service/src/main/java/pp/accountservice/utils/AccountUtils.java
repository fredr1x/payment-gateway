package pp.accountservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import pp.EventType;
import pp.FundsReservationFailedEvent;
import pp.FundsReservedEvent;
import pp.accountservice.entities.OutboxEvent;
import pp.enums.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@UtilityClass
public class AccountUtils {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public FundsReservationFailedEvent buildFundsReservationFailedEvent(UUID transferId, String reason) {
        return FundsReservationFailedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .reason(reason)
                .build();
    }

    public FundsReservedEvent buildFundsReservedEvent(UUID transferId, BigDecimal amount, Currency currency) {
        return FundsReservedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .amount(amount)
                .currency(currency)
                .build();
    }

    public OutboxEvent buildOutboxEvent(FundsReservationFailedEvent event) throws JsonProcessingException {
        return OutboxEvent.builder()
                .eventId(event.eventId())
                .eventType(EventType.FUNDS_RESERVATION_FAILED.name())
                .payload(objectMapper.writeValueAsString(event))
                .createdAt(Instant.now())
                .build();
    }

    public OutboxEvent buildOutboxEvent(FundsReservedEvent event) throws JsonProcessingException {
        return OutboxEvent.builder()
                .eventId(event.eventId())
                .eventType(EventType.FUNDS_RESERVED.name())
                .payload(objectMapper.writeValueAsString(event))
                .createdAt(Instant.now())
                .build();
    }
}

package pp.accountservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import pp.*;
import pp.accountservice.entities.Account;
import pp.accountservice.entities.OutboxEvent;
import pp.enums.Currency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@UtilityClass
public class AccountUtils {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Account buildAccount(UUID userId, Currency currency) {
        return Account.builder()
                .userId(userId)
                .currency(currency)
                .balance(BigDecimal.ZERO)
                .createdAt(Instant.now())
                .build();
    }

    public FundsReservationFailedEvent buildFundsReservationFailedEvent(UUID transferId, String reason) {
        return FundsReservationFailedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .reason(reason)
                .build();
    }

    public FundsReservedEvent buildFundsReservedEvent(UUID transferId) {
        return FundsReservedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .build();
    }

    public CreditFailedEvent buildCreditFailedEvent(UUID transferId, String reason) {
        return CreditFailedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .reason(reason)
                .build();
    }

    public FundsCreditedEvent buildFundsCreditedEvent(UUID transferId) {
        return FundsCreditedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .build();
    }

    public OutboxEvent buildOutboxEvent(Object event, String eventType) throws JsonProcessingException {
        return OutboxEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(eventType)
                .payload(objectMapper.writeValueAsString(event))
                .createdAt(Instant.now())
                .build();
    }
}

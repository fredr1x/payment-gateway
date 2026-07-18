package pp;

import lombok.Builder;
import pp.enums.Currency;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record FundsReservedEvent(
        UUID eventId,
        UUID transferId,
        BigDecimal amount,
        Currency currency
)
{}

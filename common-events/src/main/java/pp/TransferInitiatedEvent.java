package pp;

import lombok.Builder;
import pp.enums.Currency;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record TransferInitiatedEvent(
        UUID eventId,
        UUID transferId,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        Currency currency
)
{}

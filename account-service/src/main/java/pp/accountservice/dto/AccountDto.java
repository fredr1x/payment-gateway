package pp.accountservice.dto;

import pp.enums.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountDto(
        UUID id,
        Currency currency,
        BigDecimal balance
)
{}

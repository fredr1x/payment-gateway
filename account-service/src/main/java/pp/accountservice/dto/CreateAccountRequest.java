package pp.accountservice.dto;

import pp.enums.Currency;

public record CreateAccountRequest(
    Currency currency
)
{}

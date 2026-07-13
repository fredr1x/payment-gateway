package pp.paymentservice.dto;

import pp.paymentservice.enums.TransferStatus;

import java.util.UUID;

public record TransferResponse(
        UUID id,
        TransferStatus status
)
{}

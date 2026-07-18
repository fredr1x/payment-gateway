package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record TransferFailedEvent(
        UUID eventId,
        UUID transferId,
        String reason
)
{}

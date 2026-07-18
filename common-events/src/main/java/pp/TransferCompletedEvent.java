package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record TransferCompletedEvent(
        UUID eventId,
        UUID transferId
)
{}

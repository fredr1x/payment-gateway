package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record FundsReleaseRequestedEvent(
        UUID eventId,
        UUID transferId
)
{}

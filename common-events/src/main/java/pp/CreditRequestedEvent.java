package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record CreditRequestedEvent(
        UUID eventId,
        UUID transferId
)
{}

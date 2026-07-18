package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record CreditFailedEvent(
        UUID eventId,
        UUID transferId,
        String reason
)
{}

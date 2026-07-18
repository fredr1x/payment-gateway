package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record FundsReservationFailedEvent(
        UUID eventId,
        UUID transferId,
        String reason
)
{}

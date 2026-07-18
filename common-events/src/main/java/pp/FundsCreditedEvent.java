package pp;

import lombok.Builder;

import java.util.UUID;

@Builder
public record FundsCreditedEvent(
        UUID eventId,
        UUID transferId
)
{}

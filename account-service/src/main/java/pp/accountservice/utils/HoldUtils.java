package pp.accountservice.utils;

import lombok.experimental.UtilityClass;
import pp.accountservice.entities.Hold;
import pp.enums.HoldStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@UtilityClass
public class HoldUtils {

    public Hold buildHold(UUID transferId, UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
        return Hold.builder()
                .fromAccountId(fromAccountId)
                .toAccountId(toAccountId)
                .transferId(transferId)
                .amount(amount)
                .status(HoldStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();
    }
}

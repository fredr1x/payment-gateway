package pp.accountservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.accountservice.entities.Hold;
import pp.accountservice.repository.HoldRepository;
import pp.accountservice.utils.HoldUtils;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class HoldService {

    private final HoldRepository holdRepository;

    @Transactional
    public Hold createHold(UUID transferId, UUID accountId, BigDecimal amount) {
        var hold = HoldUtils.buildHold(transferId, accountId, amount);
        return holdRepository.save(hold);
    }
}

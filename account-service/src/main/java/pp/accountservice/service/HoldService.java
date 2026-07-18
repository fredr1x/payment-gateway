package pp.accountservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.accountservice.entities.Hold;
import pp.accountservice.repository.HoldRepository;
import pp.accountservice.utils.HoldUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class HoldService {

    private final HoldRepository holdRepository;

    public Optional<Hold> findOptionalEntityByTransferId(UUID transferId) {
        return holdRepository.findByTransferId(transferId);
    }

    @Transactional
    public void createHold(UUID transferId, UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
        holdRepository.save(HoldUtils.buildHold(transferId, fromAccountId, toAccountId, amount));
    }

    public void save(Hold hold) {
        holdRepository.save(hold);
    }
}

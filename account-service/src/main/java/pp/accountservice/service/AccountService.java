package pp.accountservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.TransferInitiatedEvent;
import pp.accountservice.entities.Account;
import pp.accountservice.repository.AccountRepository;
import pp.accountservice.repository.OutboxEventRepository;
import pp.accountservice.utils.AccountUtils;
import pp.enums.Currency;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class AccountService {

    private final AccountRepository accountRepository;
    private final HoldService holdService;
    private final OutboxEventRepository outboxEventRepository;

    public Optional<Account> findByIdOptional(UUID id) {
        return accountRepository.findById(id);
    }

    @Transactional
    public void reserveFunds(TransferInitiatedEvent event) {
        var fromAccountOptional = findByIdOptional(event.fromAccountId());
        var toAccountOptional = findByIdOptional(event.toAccountId());

        if (fromAccountOptional.isEmpty() || toAccountOptional.isEmpty()) {
            saveFundsReservationFailedEvent(event.transferId(), "ACCOUNT_NOT_FOUND");
            return;
        }

        var fromAccount = fromAccountOptional.get();
        if (fromAccount.getBalance().compareTo(event.amount()) < 0) {
            saveFundsReservationFailedEvent(event.transferId(), "NOT_ENOUGH_BALANCE");
            return;
        }

        var hold = holdService.createHold(event.transferId(), event.fromAccountId(), event.amount());
        saveFundsReservedEvent(event.transferId(), hold.getAmount(), event.currency());
    }

    private void saveFundsReservationFailedEvent(UUID transferId, String reason) {
        var payload = AccountUtils.buildFundsReservationFailedEvent(transferId, reason);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reservation failed event", e);
            throw new RuntimeException(e);
        }
    }

    private void saveFundsReservedEvent(UUID transferId, BigDecimal amount, Currency currency) {
        var payload = AccountUtils.buildFundsReservedEvent(transferId, amount, currency);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reserved event", e);
            throw new RuntimeException(e);
        }
    }
}

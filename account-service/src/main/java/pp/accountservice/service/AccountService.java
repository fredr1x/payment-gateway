package pp.accountservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.EventType;
import pp.TransferInitiatedEvent;
import pp.accountservice.dto.AccountDto;
import pp.accountservice.entities.Account;
import pp.accountservice.mapper.AccountMapper;
import pp.accountservice.repository.AccountRepository;
import pp.accountservice.repository.OutboxEventRepository;
import pp.accountservice.utils.AccountUtils;
import pp.enums.Currency;
import pp.enums.HoldStatus;

import java.util.List;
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
    private final AccountMapper accountMapper;


    public List<UUID> findAllIds() {
        return accountRepository.findAll().stream()
                .map(Account::getId)
                .toList();
    }

    public Optional<Account> findEntityByIdOptional(UUID id) {
        return accountRepository.findById(id);
    }

    public List<AccountDto> findAllByUserId(UUID userId) {
        return accountRepository.findAllByUserId(userId)
                .stream()
                .map(accountMapper::toDto)
                .toList();
    }

    @Transactional
    public AccountDto createAccount(UUID userId, Currency currency) {
        var existsByUserIdAndCurrency = accountRepository.existsByUserIdAndCurrency(userId, currency);
        if (existsByUserIdAndCurrency) {
            var existingAccount = accountRepository.findByUserIdAndCurrency(userId, currency);
            return accountMapper.toDto(existingAccount);
        }

        var accountToSave = AccountUtils.buildAccount(userId, currency);
        var saved = accountRepository.save(accountToSave);
        return accountMapper.toDto(saved);
    }

    @Transactional
    public void reserveFunds(TransferInitiatedEvent event) {
        var fromAccountOptional = findEntityByIdOptional(event.fromAccountId());
        var toAccountOptional = findEntityByIdOptional(event.toAccountId());

        if (fromAccountOptional.isEmpty() || toAccountOptional.isEmpty()) {
            saveFundsReservationFailedEvent(event.transferId(), "ACCOUNT_NOT_FOUND");
            return;
        }

        var fromAccount = fromAccountOptional.get();
        if (fromAccount.getBalance().compareTo(event.amount()) < 0) {
            saveFundsReservationFailedEvent(event.transferId(), "NOT_ENOUGH_BALANCE");
            return;
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(event.amount()));
        accountRepository.save(fromAccount);

        holdService.createHold(event.transferId(), event.fromAccountId(), event.toAccountId(), event.amount());
        saveFundsReservedEvent(event.transferId());
    }

    @Transactional
    public void creditFunds(UUID transferId) {
        var optionalHold = holdService.findOptionalEntityByTransferId(transferId);

        if (optionalHold.isEmpty()) {
            saveCreditFailedEvent(transferId, "HOLD_NOT_FOUND");
            return;
        }
        var hold =  optionalHold.get();

        var toAccountOptional = findEntityByIdOptional(hold.getToAccountId());
        if (toAccountOptional.isEmpty()) {
            saveCreditFailedEvent(transferId, "ACCOUNT_NOT_FOUND");
            return;
        }

        var toAccount = toAccountOptional.get();
        toAccount.setBalance(toAccount.getBalance().add(hold.getAmount()));
        hold.setStatus(HoldStatus.CAPTURED);

        accountRepository.save(toAccount);
        holdService.save(hold);
        saveFundsCreditedEvent(transferId);
    }

    @Transactional
    public void releaseFunds(UUID transferId) {
        var optionalHold = holdService.findOptionalEntityByTransferId(transferId);

        if  (optionalHold.isEmpty()) {
            saveCreditFailedEvent(transferId, "HOLD_NOT_FOUND");
            return;
        }

        var hold = optionalHold.get();

        var fromAccountOptional = findEntityByIdOptional(hold.getFromAccountId());
        if (fromAccountOptional.isEmpty()) {
            saveCreditFailedEvent(transferId, "HOLD_NOT_FOUND");
            return;
        }

        var fromAccount = fromAccountOptional.get();
        fromAccount.setBalance(fromAccount.getBalance().add(hold.getAmount()));
        hold.setStatus(HoldStatus.RELEASED);

        accountRepository.save(fromAccount);
        holdService.save(hold);

    }

    private void saveFundsReservationFailedEvent(UUID transferId, String reason) {
        var payload = AccountUtils.buildFundsReservationFailedEvent(transferId, reason);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload, EventType.FUNDS_RESERVATION_FAILED.getTopicName()));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reservation failed event", e);
            throw new RuntimeException(e);
        }
    }

    private void saveFundsReservedEvent(UUID transferId) {
        var payload = AccountUtils.buildFundsReservedEvent(transferId);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload, EventType.FUNDS_RESERVED.getTopicName()));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reserved event", e);
            throw new RuntimeException(e);
        }
    }

    private void saveCreditFailedEvent(UUID transferId, String reason) {
        var payload = AccountUtils.buildCreditFailedEvent(transferId, reason);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload, EventType.CREDIT_FAILED.getTopicName()));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reserved event", e);
            throw new RuntimeException(e);
        }
    }

    private void saveFundsCreditedEvent(UUID transferId) {
        var payload = AccountUtils.buildFundsCreditedEvent(transferId);
        try {
            outboxEventRepository.save(AccountUtils.buildOutboxEvent(payload, EventType.FUNDS_CREDITED.getTopicName()));
        } catch (JsonProcessingException e) {
            log.error("Failed to save funds reserved event", e);
            throw new RuntimeException(e);
        }
    }
}

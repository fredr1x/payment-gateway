package pp.accountservice.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pp.accountservice.dto.AccountDto;
import pp.accountservice.entities.Account;
import pp.enums.Currency;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {
    List<Account> findAllByUserId(UUID userId);

    Boolean existsByUserIdAndCurrency(UUID userId, Currency currency);

    Account findByUserIdAndCurrency(UUID userId, Currency currency);
}

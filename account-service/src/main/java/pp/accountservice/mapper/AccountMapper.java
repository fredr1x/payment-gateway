package pp.accountservice.mapper;

import org.mapstruct.Mapper;
import pp.accountservice.dto.AccountDto;
import pp.accountservice.entities.Account;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    AccountDto toDto(Account account);
}

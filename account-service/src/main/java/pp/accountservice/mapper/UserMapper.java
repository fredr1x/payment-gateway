package pp.accountservice.mapper;

import org.mapstruct.Mapper;
import pp.accountservice.dto.UserDto;
import pp.accountservice.entities.User;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserDto toDto(User user);
}

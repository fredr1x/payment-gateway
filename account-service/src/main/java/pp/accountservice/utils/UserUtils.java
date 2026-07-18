package pp.accountservice.utils;

import lombok.experimental.UtilityClass;
import pp.accountservice.dto.CreateUserRequest;
import pp.accountservice.entities.User;

import java.time.Instant;

@UtilityClass
public class UserUtils {

    public User buildUserFromRequest(CreateUserRequest request) {
        return User.builder()
                .email(request.email())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .createdAt(Instant.now())
                .build();
    }
}

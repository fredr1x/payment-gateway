package pp.accountservice.dto;

public record CreateUserRequest(
        String email,
        String firstName,
        String lastName
)
{}

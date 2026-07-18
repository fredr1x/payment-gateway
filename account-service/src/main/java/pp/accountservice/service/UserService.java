package pp.accountservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.accountservice.dto.CreateUserRequest;
import pp.accountservice.dto.UserDto;
import pp.accountservice.mapper.UserMapper;
import pp.accountservice.repository.UserRepository;
import pp.accountservice.utils.UserUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserDto getUser(UUID userId) {
        return userRepository
                .findById(userId)
                .map(userMapper::toDto)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        var existsByEmail =  userRepository.findByEmail(request.email());
        if (existsByEmail.isPresent()) {
            return userMapper.toDto(existsByEmail.get());
        }

        var userToSave = UserUtils.buildUserFromRequest(request);
        var saved = userRepository.save(userToSave);
        return userMapper.toDto(saved);
    }
}

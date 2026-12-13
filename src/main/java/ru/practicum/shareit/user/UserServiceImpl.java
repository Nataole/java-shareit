
package ru.practicum.shareit.user;

import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final Validator validator;

    @Override
    @Transactional
    public UserDto create(UserDto userDto) {
        validateUser(userDto);
        validateUniqueEmail(userDto.getEmail(), null);

        User user = UserMapper.toUser(userDto);

        return UserMapper.toUserDto(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserDto update(Long userId, UserDto userDto) {
        User user = getUser(userId);

        String name = userDto.getName() != null
                ? userDto.getName()
                : user.getName();

        String email = userDto.getEmail() != null
                ? userDto.getEmail()
                : user.getEmail();

        UserDto updatedUser = new UserDto(userId, name, email);

        validateUser(updatedUser);
        validateUniqueEmail(email, userId);

        user.setName(name);
        user.setEmail(email);

        return UserMapper.toUserDto(userRepository.save(user));
    }

    @Override
    public UserDto findById(Long userId) {
        return UserMapper.toUserDto(getUser(userId));
    }

    @Override
    public List<UserDto> findAll() {
        return userRepository.findAll().stream()
                .map(UserMapper::toUserDto)
                .toList();
    }

    @Override
    @Transactional
    public void delete(Long userId) {
        User user = getUser(userId);
        userRepository.delete(user);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Пользователь не найден: " + userId
                        ));
    }

    private void validateUniqueEmail(String email, Long excludedId) {
        boolean exists = excludedId == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(
                       email, excludedId
                );

        if (exists) {
            throw new ConflictException("Email уже используется");
        }
    }

    private void validateUser(UserDto userDto) {
        if (userDto.getName() == null
                || userDto.getEmail() == null
                || !validator.validate(userDto).isEmpty()) {
            throw new ValidationException(
                    "Некорректные данные пользователя"
            );
        }
    }
}


package ru.practicum.shareit.user;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final Validator validator;

    @Override
    public UserDto create(UserDto userDto) {
        validateUser(userDto);
        validateUniqueEmail(userDto.getEmail(), null);

        User user = UserMapper.toUser(userDto);

        return UserMapper.toUserDto(userRepository.save(user));
    }

    @Override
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

        return UserMapper.toUserDto(userRepository.update(user));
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
    public void delete(Long userId) {
        getUser(userId);

        itemRepository.deleteAllByOwnerId(userId);
        userRepository.deleteById(userId);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Пользователь не найден: " + userId
                        ));
    }

    private void validateUniqueEmail(String email, Long excludedId) {
        if (userRepository.existsByEmail(email, excludedId)) {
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

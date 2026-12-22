package ru.practicum.shareit.user;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Иван");
        user.setEmail("ivan@example.com");
    }

    @Test
    void shouldCreateUser() {
        UserDto dto = new UserDto(
                null, "Иван", "ivan@example.com"
        );

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        UserDto result = userService.create(dto);

        assertEquals(1L, result.getId());
        assertEquals("Иван", result.getName());
        assertEquals("ivan@example.com", result.getEmail());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmail() {
        UserDto dto = new UserDto(
                null, "Иван", "ivan@example.com"
        );

        when(userRepository.existsByEmailIgnoreCase(dto.getEmail()))
                .thenReturn(true);

        assertThrows(ConflictException.class,
                () -> userService.create(dto));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldUpdateName() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user)).thenReturn(user);

        UserDto result = userService.update(
                1L, new UserDto(null, "Пётр", null)
        );

        assertEquals("Пётр", result.getName());
        assertEquals("ivan@example.com", result.getEmail());
    }

    @Test
    void shouldUpdateEmail() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user)).thenReturn(user);

        UserDto result = userService.update(
                1L, new UserDto(null, null, "new@example.com")
        );

        assertEquals("Иван", result.getName());
        assertEquals("new@example.com", result.getEmail());
    }

    @Test
    void shouldRejectDuplicateEmailOnUpdate() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmailIgnoreCaseAndIdNot(
                "new@example.com", 1L
        )).thenReturn(true);

        UserDto dto = new UserDto(
                null, null, "new@example.com"
        );

        assertThrows(ConflictException.class,
                () -> userService.update(1L, dto));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldFindUserById() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        UserDto result = userService.findById(1L);

        assertEquals(1L, result.getId());
        assertEquals("Иван", result.getName());
        assertEquals("ivan@example.com", result.getEmail());
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> userService.findById(99L));
    }

    @Test
    void shouldFindAllUsers() {
        when(userRepository.findAll())
                .thenReturn(List.of(user));

        List<UserDto> result = userService.findAll();

        assertEquals(1, result.size());
        assertEquals("Иван", result.getFirst().getName());
    }

    @Test
    void shouldReturnEmptyList() {
        when(userRepository.findAll())
                .thenReturn(List.of());

        assertTrue(userService.findAll().isEmpty());
    }

    @Test
    void shouldDeleteUser() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).delete(user);
    }
}

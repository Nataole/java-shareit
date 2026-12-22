package ru.practicum.shareit.user;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldCreateAndSaveUser() {
        UserDto created = createUser();

        flushAndClear();

        assertNotNull(created.getId());

        User saved = userRepository.findById(created.getId())
                .orElseThrow();

        assertEquals("Иван", saved.getName());
        assertEquals("integration@example.com", saved.getEmail());
    }

    @Test
    void shouldUpdateSavedUser() {
        UserDto created = createUser();

        userService.update(
                created.getId(),
                new UserDto(null, "Пётр", null)
        );

        flushAndClear();

        User saved = userRepository.findById(created.getId())
                .orElseThrow();

        assertEquals("Пётр", saved.getName());
        assertEquals("integration@example.com", saved.getEmail());
    }

    @Test
    void shouldFindSavedUser() {
        UserDto created = createUser();

        flushAndClear();

        UserDto result = userService.findById(created.getId());

        assertEquals(created.getId(), result.getId());
        assertEquals(created.getName(), result.getName());
        assertEquals(created.getEmail(), result.getEmail());
    }

    @Test
    void shouldFindAllSavedUsers() {
        UserDto first = createUser();

        UserDto second = userService.create(
                new UserDto(null, "Пётр", "second@example.com")
        );

        flushAndClear();

        List<UserDto> result = userService.findAll();

        assertTrue(result.stream()
                .anyMatch(dto -> dto.getId().equals(first.getId())));

        assertTrue(result.stream()
                .anyMatch(dto -> dto.getId().equals(second.getId())));
    }

    @Test
    void shouldDeleteSavedUser() {
        UserDto created = createUser();

        userService.delete(created.getId());

        flushAndClear();

        assertFalse(userRepository.existsById(created.getId()));
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCase() {
        createUser();

        flushAndClear();

        assertThrows(ConflictException.class,
                () -> userService.create(new UserDto(
                        null, "Другой", "INTEGRATION@example.com"
                )));
    }

    private UserDto createUser() {
        return userService.create(
                new UserDto(null, "Иван", "integration@example.com")
        );
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}

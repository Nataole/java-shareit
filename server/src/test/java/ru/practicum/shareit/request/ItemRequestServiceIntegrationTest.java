package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class ItemRequestServiceIntegrationTest {

    @Autowired
    private ItemRequestService itemRequestService;

    @Autowired
    private ItemRequestRepository itemRequestRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserRepository userRepository;

    private User user;
    private User owner;

    @BeforeEach
    void setUp() {
        user = userRepository.save(
                new User(null, "Кристина", "user@test.ru")
        );

        owner = userRepository.save(
                new User(null, "Анна", "owner@test.ru")
        );
    }

    @Test
    void shouldCreateAndSaveRequest() {
        ItemRequestDto result = itemRequestService.create(
                user.getId(),
                new ItemRequestCreateDto("Нужна дрель")
        );

        ItemRequest saved = itemRequestRepository
                .findById(result.getId())
                .orElseThrow();

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreated());
        assertEquals("Нужна дрель", saved.getDescription());
        assertEquals(user.getId(), saved.getRequestor().getId());
    }

    @Test
    void shouldFindOwnRequestsSortedByCreated() {
        LocalDateTime now = LocalDateTime.now();

        ItemRequest first = itemRequestRepository.save(
                new ItemRequest(
                        null, "Нужна дрель", user, now.minusDays(1)
                )
        );

        ItemRequest second = itemRequestRepository.save(
                new ItemRequest(
                        null, "Нужен молоток", user, now
                )
        );

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(user.getId());

        assertEquals(2, result.size());
        assertEquals(second.getId(), result.get(0).getId());
        assertEquals(first.getId(), result.get(1).getId());
    }

    @Test
    void shouldFindOnlyOtherUsersRequests() {
        itemRequestService.create(
                user.getId(),
                new ItemRequestCreateDto("Мой запрос")
        );

        ItemRequestDto otherRequest = itemRequestService.create(
                owner.getId(),
                new ItemRequestCreateDto("Чужой запрос")
        );

        List<ItemRequestDto> result =
                itemRequestService.findAllByOtherUsers(user.getId());

        assertEquals(1, result.size());
        assertEquals(otherRequest.getId(), result.getFirst().getId());
    }

    @Test
    void shouldFindRequestWithCreatedItem() {
        ItemRequestDto request = itemRequestService.create(
                user.getId(),
                new ItemRequestCreateDto("Нужна дрель")
        );

        assertTrue(request.getItems().isEmpty());

        ItemDto item = itemService.create(
                owner.getId(),
                new ItemDto(
                        null,
                        "Дрель",
                        "Ударная дрель",
                        true,
                        request.getId()
                )
        );

        assertEquals(request.getId(), item.getRequestId());

        ItemRequestDto result = itemRequestService.findById(
                user.getId(), request.getId()
        );

        assertEquals(1, result.getItems().size());
        assertEquals(item.getId(), result.getItems().getFirst().getId());
        assertEquals("Дрель", result.getItems().getFirst().getName());
        assertEquals(owner.getId(),
                result.getItems().getFirst().getOwnerId());
    }
}

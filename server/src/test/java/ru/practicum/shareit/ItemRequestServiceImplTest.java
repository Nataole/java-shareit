package ru.practicum.shareit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.request.ItemRequestServiceImpl;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ItemRequestServiceImplTest {

    @Mock
    private ItemRequestRepository itemRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private ItemRequestServiceImpl itemRequestService;

    @Test
    void shouldCreateRequest() {
        User user = new User(1L, "Кристина", "user@mail.ru");

        ItemRequestCreateDto dto =
                new ItemRequestCreateDto("Нужна дрель");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository.save(any(ItemRequest.class)))
                .thenAnswer(invocation -> {
                    ItemRequest request = invocation.getArgument(0);
                    request.setId(1L);
                    return request;
                });

        ItemRequestDto result = itemRequestService.create(1L, dto);

        assertEquals(1L, result.getId());
        assertEquals("Нужна дрель", result.getDescription());
        assertNotNull(result.getCreated());
        assertTrue(result.getItems().isEmpty());

        verify(itemRequestRepository).save(any(ItemRequest.class));
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        ItemRequestCreateDto dto =
                new ItemRequestCreateDto("Нужна дрель");

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> itemRequestService.create(99L, dto)
        );

        verifyNoInteractions(itemRequestRepository);
    }

    @Test
    void shouldFindRequestById() {
        User user = new User(1L, "Кристина", "user@mail.ru");
        User owner = new User(2L, "Анна", "anna@mail.ru");

        ItemRequest request = new ItemRequest(
                1L, "Нужна дрель", user, LocalDateTime.now()
        );

        Item item = new Item(
                1L, "Дрель", "Ударная дрель", true, owner, request
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository.findById(1L))
                .thenReturn(Optional.of(request));

        when(itemRepository.findAllByRequestId(1L))
                .thenReturn(List.of(item));

        ItemRequestDto result = itemRequestService.findById(1L, 1L);

        assertEquals(1L, result.getId());
        assertEquals("Нужна дрель", result.getDescription());
        assertEquals(1, result.getItems().size());
        assertEquals("Дрель", result.getItems().getFirst().getName());
        assertEquals(2L, result.getItems().getFirst().getOwnerId());
    }

    @Test
    void shouldThrowExceptionWhenRequestNotFound() {
        User user = new User(1L, "Кристина", "user@mail.ru");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> itemRequestService.findById(1L, 99L)
        );

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldReturnEmptyListWhenUserHasNoRequests() {
        User user = new User(1L, "Кристина", "user@mail.ru");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository
                .findAllByRequestorIdOrderByCreatedDesc(1L))
                .thenReturn(List.of());

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(1L);

        assertTrue(result.isEmpty());

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldFindAllOwnRequestsWithItems() {
        User user = new User(1L, "Кристина", "user@mail.ru");
        User owner = new User(2L, "Анна", "anna@mail.ru");

        LocalDateTime now = LocalDateTime.now();

        ItemRequest firstRequest = new ItemRequest(
                1L, "Нужна дрель", user, now.minusDays(1)
        );

        ItemRequest secondRequest = new ItemRequest(
                2L, "Нужен молоток", user, now
        );

        Item item = new Item(
                1L, "Дрель", "Ударная дрель", true, owner, firstRequest
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository
                .findAllByRequestorIdOrderByCreatedDesc(1L))
                .thenReturn(List.of(secondRequest, firstRequest));

        when(itemRepository.findAllByRequestIdIn(List.of(2L, 1L)))
                .thenReturn(List.of(item));

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(1L);

        assertEquals(2, result.size());

        assertEquals(2L, result.get(0).getId());
        assertTrue(result.get(0).getItems().isEmpty());

        assertEquals(1L, result.get(1).getId());
        assertEquals(1, result.get(1).getItems().size());
        assertEquals("Дрель",
                result.get(1).getItems().getFirst().getName());

        verify(itemRepository)
                .findAllByRequestIdIn(List.of(2L, 1L));
    }

    @Test
    void shouldFindRequestsOfOtherUsers() {
        User user = new User(1L, "Кристина", "user@mail.ru");
        User otherUser = new User(2L, "Анна", "anna@mail.ru");

        ItemRequest request = new ItemRequest(
                1L, "Нужна лестница", otherUser, LocalDateTime.now()
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(itemRequestRepository
                .findAllByRequestorIdNotOrderByCreatedDesc(1L))
                .thenReturn(List.of(request));

        when(itemRepository.findAllByRequestIdIn(List.of(1L)))
                .thenReturn(List.of());

        List<ItemRequestDto> result =
                itemRequestService.findAllByOtherUsers(1L);

        assertEquals(1, result.size());
        assertEquals("Нужна лестница",
                result.getFirst().getDescription());
        assertTrue(result.getFirst().getItems().isEmpty());
    }
}

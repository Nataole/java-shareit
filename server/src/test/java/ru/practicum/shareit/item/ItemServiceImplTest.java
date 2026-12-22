package ru.practicum.shareit.item;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.model.Comment;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
public class ItemServiceImplTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ItemRequestRepository itemRequestRepository;

    @InjectMocks
    private ItemServiceImpl itemService;

    private User owner;
    private Item item;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setName("Иван");
        owner.setEmail("ivan@example.com");

        item = new Item();
        item.setId(1L);
        item.setName("Дрель");
        item.setDescription("Ударная дрель");
        item.setAvailable(true);
        item.setOwner(owner);
    }

    @Test
    void shouldCreateItem() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.save(any(Item.class)))
                .thenAnswer(invocation -> {
                    Item saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        ItemDto dto = new ItemDto(
                null, "Дрель", "Ударная дрель", true, null
        );

        ItemDto result = itemService.create(1L, dto);

        assertEquals(1L, result.getId());
        assertEquals("Дрель", result.getName());
        assertTrue(result.getAvailable());
    }

    @Test
    void shouldRejectCreateWhenUserNotFound() {
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        ItemDto dto = new ItemDto(
                null, "Дрель", "Описание", true, null
        );

        assertThrows(NotFoundException.class,
                () -> itemService.create(99L, dto));

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldRejectCreateWhenRequestNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRequestRepository.findById(99L))
                .thenReturn(Optional.empty());

        ItemDto dto = new ItemDto(
                null, "Дрель", "Описание", true, 99L
        );

        assertThrows(NotFoundException.class,
                () -> itemService.create(1L, dto));
    }

    @Test
    void shouldUpdateName() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(itemRepository.save(item)).thenReturn(item);

        ItemDto dto = new ItemDto(
                null, "Новая дрель", null, null, null
        );

        ItemDto result = itemService.update(1L, 1L, dto);

        assertEquals("Новая дрель", result.getName());
        assertEquals("Ударная дрель", result.getDescription());
        assertTrue(result.getAvailable());
    }

    @Test
    void shouldUpdateDescriptionAndAvailability() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(itemRepository.save(item)).thenReturn(item);

        ItemDto dto = new ItemDto(
                null, null, "Новое описание", false, null
        );

        ItemDto result = itemService.update(1L, 1L, dto);

        assertEquals("Дрель", result.getName());
        assertEquals("Новое описание", result.getDescription());
        assertEquals(false, result.getAvailable());
    }

    @Test
    void shouldRejectUpdateByAnotherUser() {
        User anotherUser = new User();
        anotherUser.setId(2L);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(anotherUser));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        ItemDto dto = new ItemDto(
                null, "Новое имя", null, null, null
        );

        assertThrows(NotFoundException.class,
                () -> itemService.update(2L, 1L, dto));
    }

    @Test
    void shouldRejectUpdateWhenItemNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findById(99L))
                .thenReturn(Optional.empty());

        ItemDto dto = new ItemDto(
                null, "Новое имя", null, null, null
        );

        assertThrows(NotFoundException.class,
                () -> itemService.update(1L, 99L, dto));
    }

    @Test
    void shouldSearchItems() {
        when(itemRepository.search("дрель"))
                .thenReturn(List.of(item));

        List<ItemDto> result = itemService.search("дрель");

        assertEquals(1, result.size());
        assertEquals("Дрель", result.getFirst().getName());
    }

    @Test
    void shouldReturnEmptyListForBlankSearch() {
        assertTrue(itemService.search("   ").isEmpty());

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldReturnEmptyListForNullSearch() {
        assertTrue(itemService.search(null).isEmpty());

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldFindItemWithBookingsForOwner() {
        LocalDateTime now = LocalDateTime.now();

        Booking last = createBooking(1L, now.minusDays(2));
        Booking next = createBooking(2L, now.plusDays(2));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(bookingRepository
                .findFirstByItemIdAndStatusAndStartLessThanEqualOrderByStartDesc(
                        eq(1L), eq(BookingStatus.APPROVED),
                        any(LocalDateTime.class)
                )).thenReturn(Optional.of(last));

        when(bookingRepository
                .findFirstByItemIdAndStatusAndStartAfterOrderByStartAsc(
                        eq(1L), eq(BookingStatus.APPROVED),
                        any(LocalDateTime.class)
                )).thenReturn(Optional.of(next));

        ItemDetailsDto result = itemService.findById(1L, 1L);

        assertEquals("Дрель", result.getName());
        assertEquals(1L, result.getLastBooking().getId());
        assertEquals(2L, result.getNextBooking().getId());
    }

    @Test
    void shouldHideBookingsFromAnotherUser() {
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        ItemDetailsDto result = itemService.findById(2L, 1L);

        assertEquals("Дрель", result.getName());
        assertNull(result.getLastBooking());
        assertNull(result.getNextBooking());

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void shouldFindItemWithoutBookings() {
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        ItemDetailsDto result = itemService.findById(1L, 1L);

        assertEquals(1L, result.getId());
        assertNull(result.getLastBooking());
        assertNull(result.getNextBooking());
        assertTrue(result.getComments().isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenOwnerHasNoItems() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findAllByOwnerIdOrderByIdAsc(1L))
                .thenReturn(List.of());

        assertTrue(itemService.findAllByOwnerId(1L).isEmpty());

        verifyNoInteractions(bookingRepository, commentRepository);
    }

    @Test
    void shouldFindOwnerItemsWithBookingsAndComments() {
        LocalDateTime now = LocalDateTime.now();

        Booking old = createBooking(1L, now.minusDays(5));
        Booking last = createBooking(2L, now.minusDays(2));
        Booking next = createBooking(3L, now.plusDays(2));
        Booking later = createBooking(4L, now.plusDays(5));

        Comment comment = new Comment(
                1L, "Хорошая дрель", item, createBooker(), now
        );

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findAllByOwnerIdOrderByIdAsc(1L))
                .thenReturn(List.of(item));

        when(bookingRepository
                .findAllByItemIdInAndStatusOrderByStartAsc(
                        List.of(1L), BookingStatus.APPROVED
                )).thenReturn(List.of(old, last, next, later));

        when(commentRepository
                .findAllByItemIdInOrderByCreatedDesc(List.of(1L)))
                .thenReturn(List.of(comment));

        List<ItemDetailsDto> result =
                itemService.findAllByOwnerId(1L);

        assertEquals(1, result.size());

        ItemDetailsDto details = result.getFirst();

        assertEquals(2L, details.getLastBooking().getId());
        assertEquals(3L, details.getNextBooking().getId());
        assertEquals(1, details.getComments().size());
        assertEquals("Хорошая дрель",
                details.getComments().getFirst().getText());
    }

    @Test
    void shouldAddCommentAfterCompletedBooking() {
        User author = createBooker();

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(author));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(bookingRepository
                .existsByItemIdAndBookerIdAndStatusAndEndBefore(
                        eq(1L), eq(2L), eq(BookingStatus.APPROVED),
                        any(LocalDateTime.class)
                )).thenReturn(true);

        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> {
                    Comment saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        CommentDto dto = new CommentDto(
                null, "Отличная вещь", null, null
        );

        CommentDto result = itemService.addComment(2L, 1L, dto);

        assertEquals(1L, result.getId());
        assertEquals("Отличная вещь", result.getText());
        assertEquals("Пётр", result.getAuthorName());
    }

    @Test
    void shouldRejectCommentWithoutCompletedBooking() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(createBooker()));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        CommentDto dto = new CommentDto(
                null, "Комментарий", null, null
        );

        assertThrows(ValidationException.class,
                () -> itemService.addComment(2L, 1L, dto));

        verifyNoInteractions(commentRepository);
    }

    private User createBooker() {
        User booker = new User();
        booker.setId(2L);
        booker.setName("Пётр");
        booker.setEmail("petr@example.com");

        return booker;
    }

    private Booking createBooking(Long id, LocalDateTime start) {
        return new Booking(
                id,
                start,
                start.plusHours(2),
                item,
                createBooker(),
                BookingStatus.APPROVED
        );
    }
}

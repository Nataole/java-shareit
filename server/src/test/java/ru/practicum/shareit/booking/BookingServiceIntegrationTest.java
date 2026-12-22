package ru.practicum.shareit.booking;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserDto;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.UserService;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class BookingServiceIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private UserDto owner;
    private UserDto booker;
    private ItemDto item;

    @BeforeEach
    void setUp() {
        owner = userService.create(
                new UserDto(null, "Иван", "owner@example.com")
        );

        booker = userService.create(
                new UserDto(null, "Пётр", "booker@example.com")
        );

        item = itemService.create(
                owner.getId(),
                new ItemDto(null, "Дрель", "Описание", true, null)
        );
    }

    @Test
    void shouldCreateAndSaveBooking() {
        BookingDto created = createBooking();

        flushAndClear();

        assertNotNull(created.getId());

        Booking saved = bookingRepository.findById(created.getId())
                .orElseThrow();

        assertEquals(BookingStatus.WAITING, saved.getStatus());
        assertEquals(item.getId(), saved.getItem().getId());
        assertEquals(booker.getId(), saved.getBooker().getId());
    }

    @Test
    void shouldApproveSavedBooking() {
        BookingDto created = createBooking();

        bookingService.approve(
                owner.getId(), created.getId(), true
        );

        flushAndClear();

        Booking saved = bookingRepository.findById(created.getId())
                .orElseThrow();

        assertEquals(BookingStatus.APPROVED, saved.getStatus());
    }

    @Test
    void shouldRejectSavedBooking() {
        BookingDto created = createBooking();

        bookingService.approve(
                owner.getId(), created.getId(), false
        );

        flushAndClear();

        Booking saved = bookingRepository.findById(created.getId())
                .orElseThrow();

        assertEquals(BookingStatus.REJECTED, saved.getStatus());
    }

    @Test
    void shouldFindSavedBooking() {
        BookingDto created = createBooking();

        flushAndClear();

        BookingDto result = bookingService.findById(
                booker.getId(), created.getId()
        );

        assertEquals(created.getId(), result.getId());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals(booker.getId(), result.getBooker().getId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldFilterBookingsByState(boolean ownerMode) {
        LocalDateTime now = LocalDateTime.now();

        Long past = saveBooking(
                item.getId(), booker.getId(),
                now.minusDays(3), now.minusDays(2),
                BookingStatus.APPROVED
        );

        Long current = saveBooking(
                item.getId(), booker.getId(),
                now.minusHours(1), now.plusHours(1),
                BookingStatus.APPROVED
        );

        Long future = saveBooking(
                item.getId(), booker.getId(),
                now.plusDays(2), now.plusDays(3),
                BookingStatus.WAITING
        );

        Long rejected = saveBooking(
                item.getId(), booker.getId(),
                now.plusDays(4), now.plusDays(5),
                BookingStatus.REJECTED
        );

        ItemDto anotherItem = itemService.create(
                booker.getId(),
                new ItemDto(
                        null, "Молоток", "Описание", true, null
                )
        );

        saveBooking(
                anotherItem.getId(), owner.getId(),
                now.plusDays(6), now.plusDays(7),
                BookingStatus.WAITING
        );

        flushAndClear();

        assertEquals(
                List.of(rejected, future, current, past),
                findBookingIds(ownerMode, BookingState.ALL)
        );

        assertEquals(
                List.of(current),
                findBookingIds(ownerMode, BookingState.CURRENT)
        );

        assertEquals(
                List.of(past),
                findBookingIds(ownerMode, BookingState.PAST)
        );

        assertEquals(
                List.of(rejected, future),
                findBookingIds(ownerMode, BookingState.FUTURE)
        );

        assertEquals(
                List.of(future),
                findBookingIds(ownerMode, BookingState.WAITING)
        );

        assertEquals(
                List.of(rejected),
                findBookingIds(ownerMode, BookingState.REJECTED)
        );
    }

    private BookingDto createBooking() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        return bookingService.create(
                booker.getId(),
                new BookingRequestDto(
                        item.getId(), start, start.plusHours(2)
                )
        );
    }

    private Long saveBooking(
            Long itemId, Long bookerId,
            LocalDateTime start, LocalDateTime end,
            BookingStatus status) {

        Item savedItem = itemRepository.findById(itemId)
                .orElseThrow();

        User savedBooker = userRepository.findById(bookerId)
                .orElseThrow();

        return bookingRepository.save(new Booking(
                null, start, end, savedItem, savedBooker, status
        )).getId();
    }

    private List<Long> findBookingIds(
            boolean ownerMode, BookingState state) {

        List<BookingDto> bookings = ownerMode
                ? bookingService.findAllByOwnerId(owner.getId(), state)
                : bookingService.findAllByBookerId(booker.getId(), state);

        return bookings.stream()
                .map(BookingDto::getId)
                .toList();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}

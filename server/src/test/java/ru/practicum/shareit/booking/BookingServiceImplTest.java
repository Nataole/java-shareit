package ru.practicum.shareit.booking;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.data.domain.Sort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
public class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private User owner;
    private User booker;
    private Item item;
    private Booking booking;
    private BookingRequestDto requestDto;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setName("Иван");
        owner.setEmail("ivan@example.com");

        booker = new User();
        booker.setId(2L);
        booker.setName("Пётр");
        booker.setEmail("petr@example.com");

        item = new Item();
        item.setId(1L);
        item.setName("Дрель");
        item.setDescription("Ударная дрель");
        item.setAvailable(true);
        item.setOwner(owner);

        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(2);

        requestDto = new BookingRequestDto(1L, start, end);

        booking = new Booking(
                1L, start, end, item, booker,
                BookingStatus.WAITING
        );
    }

    @Test
    void shouldCreateBooking() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> {
                    Booking saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        BookingDto result = bookingService.create(2L, requestDto);

        assertEquals(1L, result.getId());
        assertEquals(BookingStatus.WAITING, result.getStatus());
        assertEquals(2L, result.getBooker().getId());
        assertEquals(1L, result.getItem().getId());
        assertEquals(requestDto.getStart(), result.getStart());
        assertEquals(requestDto.getEnd(), result.getEnd());

        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void shouldRejectBookingOwnItem() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(NotFoundException.class,
                () -> bookingService.create(1L, requestDto));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void shouldRejectUnavailableItem() {
        item.setAvailable(false);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(ValidationException.class,
                () -> bookingService.create(2L, requestDto));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void shouldRejectUnknownBooker() {
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.create(99L, requestDto));
    }

    @Test
    void shouldRejectUnknownItem() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        when(itemRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.create(2L, requestDto));
    }

    @Test
    void shouldApproveBooking() {
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        when(bookingRepository.save(booking))
                .thenReturn(booking);

        BookingDto result = bookingService.approve(1L, 1L, true);

        assertEquals(BookingStatus.APPROVED, result.getStatus());

        verify(bookingRepository).save(booking);
    }

    @Test
    void shouldRejectBooking() {
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        when(bookingRepository.save(booking))
                .thenReturn(booking);

        BookingDto result = bookingService.approve(1L, 1L, false);

        assertEquals(BookingStatus.REJECTED, result.getStatus());

        verify(bookingRepository).save(booking);
    }

    @Test
    void shouldRejectApprovalByAnotherUser() {
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(ForbiddenException.class,
                () -> bookingService.approve(2L, 1L, true));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void shouldRejectAlreadyProcessedBooking() {
        booking.setStatus(BookingStatus.APPROVED);

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(ValidationException.class,
                () -> bookingService.approve(1L, 1L, true));

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void shouldFindBookingByBooker() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        BookingDto result = bookingService.findById(2L, 1L);

        assertEquals(1L, result.getId());
        assertEquals(2L, result.getBooker().getId());
    }

    @Test
    void shouldFindBookingByOwner() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        BookingDto result = bookingService.findById(1L, 1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void shouldHideBookingFromAnotherUser() {
        User anotherUser = new User();
        anotherUser.setId(3L);

        when(userRepository.findById(3L))
                .thenReturn(Optional.of(anotherUser));

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(3L, 1L));
    }

    @Test
    void shouldThrowExceptionWhenBookingNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        when(bookingRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(2L, 99L));
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void shouldFindBookingsByBookerAndState(BookingState state) {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        Sort sort = Sort.by(Sort.Direction.DESC, "start");

        switch (state) {
            case ALL -> when(bookingRepository
                    .findAllByBookerId(2L, sort))
                    .thenReturn(List.of(booking));

            case CURRENT -> when(bookingRepository
                    .findAllByBookerIdAndStartLessThanEqualAndEndGreaterThanEqual(
                            eq(2L),
                            any(LocalDateTime.class),
                            any(LocalDateTime.class),
                            eq(sort)
                    )).thenReturn(List.of(booking));

            case PAST -> when(bookingRepository
                    .findAllByBookerIdAndEndBefore(
                            eq(2L), any(LocalDateTime.class), eq(sort)
                    )).thenReturn(List.of(booking));

            case FUTURE -> when(bookingRepository
                    .findAllByBookerIdAndStartAfter(
                            eq(2L), any(LocalDateTime.class), eq(sort)
                    )).thenReturn(List.of(booking));

            case WAITING -> when(bookingRepository
                    .findAllByBookerIdAndStatus(
                            2L, BookingStatus.WAITING, sort
                    )).thenReturn(List.of(booking));

            case REJECTED -> when(bookingRepository
                    .findAllByBookerIdAndStatus(
                            2L, BookingStatus.REJECTED, sort
                    )).thenReturn(List.of(booking));
        }

        List<BookingDto> result =
                bookingService.findAllByBookerId(2L, state);

        assertEquals(1, result.size());
        assertEquals(1L, result.getFirst().getId());
        assertEquals(2L, result.getFirst().getBooker().getId());
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void shouldFindBookingsByOwnerAndState(BookingState state) {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        Sort sort = Sort.by(Sort.Direction.DESC, "start");

        switch (state) {
            case ALL -> when(bookingRepository
                    .findAllByItemOwnerId(1L, sort))
                    .thenReturn(List.of(booking));

            case CURRENT -> when(bookingRepository
                    .findAllByItemOwnerIdAndStartLessThanEqualAndEndGreaterThanEqual(
                            eq(1L),
                            any(LocalDateTime.class),
                            any(LocalDateTime.class),
                            eq(sort)
                    )).thenReturn(List.of(booking));

            case PAST -> when(bookingRepository
                    .findAllByItemOwnerIdAndEndBefore(
                            eq(1L), any(LocalDateTime.class), eq(sort)
                    )).thenReturn(List.of(booking));

            case FUTURE -> when(bookingRepository
                    .findAllByItemOwnerIdAndStartAfter(
                            eq(1L), any(LocalDateTime.class), eq(sort)
                    )).thenReturn(List.of(booking));

            case WAITING -> when(bookingRepository
                    .findAllByItemOwnerIdAndStatus(
                            1L, BookingStatus.WAITING, sort
                    )).thenReturn(List.of(booking));

            case REJECTED -> when(bookingRepository
                    .findAllByItemOwnerIdAndStatus(
                            1L, BookingStatus.REJECTED, sort
                    )).thenReturn(List.of(booking));
        }

        List<BookingDto> result =
                bookingService.findAllByOwnerId(1L, state);

        assertEquals(1, result.size());
        assertEquals(1L, result.getFirst().getId());
        assertEquals(1L, result.getFirst().getItem().getId());
    }
}

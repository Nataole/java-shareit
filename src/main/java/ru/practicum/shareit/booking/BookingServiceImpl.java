package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {
    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public BookingDto create(Long userId, BookingRequestDto bookingDto) {
        User booker = getUser(userId);
        Item item = getItem(bookingDto.getItemId());

        if (item.getOwner().getId().equals(userId)) {
            throw new NotFoundException(
                    "Нельзя бронировать собственную вещь"
            );
        }

        if (!item.isAvailable()) {
            throw new ValidationException(
                    "Вещь недоступна для бронирования"
            );
        }

        if (!bookingDto.getEnd().isAfter(bookingDto.getStart())) {
            throw new ValidationException(
                    "Дата окончания должна быть позже даты начала"
            );
        }

        Booking booking = BookingMapper.toBooking(
                bookingDto, item, booker
        );

        return BookingMapper.toBookingDto(
                bookingRepository.save(booking)
        );
    }

    @Override
    @Transactional
    public BookingDto approve(Long userId, Long bookingId, boolean approved) {
        Booking booking = getBooking(bookingId);

        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Только владелец вещи может подтверждать бронирование"
            );
        }

        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new ValidationException(
                    "Бронирование уже обработано"
            );
        }

        booking.setStatus(approved
                ? BookingStatus.APPROVED
                : BookingStatus.REJECTED);

        return BookingMapper.toBookingDto(
                bookingRepository.save(booking)
        );
    }

    @Override
    public BookingDto findById(Long userId, Long bookingId) {
        getUser(userId);

        Booking booking = getBooking(bookingId);

        boolean isBooker = booking.getBooker().getId().equals(userId);
        boolean isOwner = booking.getItem().getOwner().getId().equals(userId);

        if (!isBooker && !isOwner) {
            throw new NotFoundException(
                    "Бронирование недоступно пользователю"
            );
        }

        return BookingMapper.toBookingDto(booking);
    }

    @Override
    public List<BookingDto> findAllByBookerId(Long userId, BookingState state) {
        getUser(userId);

        LocalDateTime now = LocalDateTime.now();
        Sort sort = Sort.by(Sort.Direction.DESC, "start");

        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository.findAllByBookerId(
                    userId, sort
            );

            case CURRENT -> bookingRepository
                    .findAllByBookerIdAndStartLessThanEqualAndEndGreaterThanEqual(
                            userId, now, now, sort
                    );

            case PAST -> bookingRepository.findAllByBookerIdAndEndBefore(
                    userId, now, sort
            );

            case FUTURE -> bookingRepository.findAllByBookerIdAndStartAfter(
                    userId, now, sort
            );

            case WAITING -> bookingRepository.findAllByBookerIdAndStatus(
                    userId, BookingStatus.WAITING, sort
            );

            case REJECTED -> bookingRepository.findAllByBookerIdAndStatus(
                    userId, BookingStatus.REJECTED, sort
            );
        };

        return bookings.stream()
                .map(BookingMapper::toBookingDto)
                .toList();
    }

    @Override
    public List<BookingDto> findAllByOwnerId(Long userId, BookingState state) {
        getUser(userId);

        LocalDateTime now = LocalDateTime.now();
        Sort sort = Sort.by(Sort.Direction.DESC, "start");

        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository.findAllByItemOwnerId(
                    userId, sort
            );

            case CURRENT -> bookingRepository
                    .findAllByItemOwnerIdAndStartLessThanEqualAndEndGreaterThanEqual(
                            userId, now, now, sort
                    );

            case PAST -> bookingRepository.findAllByItemOwnerIdAndEndBefore(
                    userId, now, sort
            );

            case FUTURE -> bookingRepository.findAllByItemOwnerIdAndStartAfter(
                    userId, now, sort
            );

            case WAITING -> bookingRepository.findAllByItemOwnerIdAndStatus(
                    userId, BookingStatus.WAITING, sort
            );

            case REJECTED -> bookingRepository.findAllByItemOwnerIdAndStatus(
                    userId, BookingStatus.REJECTED, sort
            );
        };

        return bookings.stream()
                .map(BookingMapper::toBookingDto)
                .toList();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Пользователь не найден: " + userId
                        ));
    }

    private Item getItem(Long itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Вещь не найдена: " + itemId
                        ));
    }

    private Booking getBooking(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Бронирование не найдено: " + bookingId
                        ));
    }
}

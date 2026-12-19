package ru.practicum.shareit.booking;

import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;

import java.util.List;

public interface BookingService {
    BookingDto create(Long userId, BookingRequestDto bookingDto);

    BookingDto approve(Long userId, Long bookingId, boolean approved);

    BookingDto findById(Long userId, Long bookingId);

    List<BookingDto> findAllByBookerId(Long userId, BookingState state);

    List<BookingDto> findAllByOwnerId(Long userId, BookingState state);
}

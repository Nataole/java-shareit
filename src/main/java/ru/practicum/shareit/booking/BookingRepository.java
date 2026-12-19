package ru.practicum.shareit.booking;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findAllByBookerId(Long bookerId, Sort sort);

    List<Booking> findAllByBookerIdAndStartLessThanEqualAndEndGreaterThanEqual(
            Long bookerId, LocalDateTime start, LocalDateTime end, Sort sort
    );

    List<Booking> findAllByBookerIdAndEndBefore(
            Long bookerId, LocalDateTime now, Sort sort
    );

    List<Booking> findAllByBookerIdAndStartAfter(
            Long bookerId, LocalDateTime now, Sort sort
    );

    List<Booking> findAllByBookerIdAndStatus(
            Long bookerId, BookingStatus status, Sort sort
    );

    List<Booking> findAllByItemOwnerId(Long ownerId, Sort sort);

    List<Booking> findAllByItemOwnerIdAndStartLessThanEqualAndEndGreaterThanEqual(
            Long ownerId, LocalDateTime start, LocalDateTime end, Sort sort
    );

    List<Booking> findAllByItemOwnerIdAndEndBefore(
            Long ownerId, LocalDateTime now, Sort sort
    );

    List<Booking> findAllByItemOwnerIdAndStartAfter(
            Long ownerId, LocalDateTime now, Sort sort
    );

    List<Booking> findAllByItemOwnerIdAndStatus(
            Long ownerId, BookingStatus status, Sort sort
    );

    Optional<Booking> findFirstByItemIdAndStatusAndStartLessThanEqualOrderByStartDesc(
            Long itemId, BookingStatus status, LocalDateTime now
    );

    Optional<Booking> findFirstByItemIdAndStatusAndStartAfterOrderByStartAsc(
            Long itemId, BookingStatus status, LocalDateTime now
    );

    boolean existsByItemIdAndBookerIdAndStatusAndEndBefore(
            Long itemId,
            Long bookerId,
            BookingStatus status,
            LocalDateTime now
    );

    List<Booking> findAllByItemIdInAndStatusOrderByStartAsc(
            List<Long> itemIds,
            BookingStatus status
    );
}

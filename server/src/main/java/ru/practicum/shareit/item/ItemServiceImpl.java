package ru.practicum.shareit.item;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingShortDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;
    private final ItemRequestRepository itemRequestRepository;

    @Override
    @Transactional
    public ItemDto create(Long userId, ItemDto itemDto) {
        User owner = getUser(userId);


        ItemRequest request = null;

        if (itemDto.getRequestId() != null) {
            request = itemRequestRepository
                    .findById(itemDto.getRequestId())
                    .orElseThrow(() ->
                            new NotFoundException(
                                    "Запрос не найден: "
                                            + itemDto.getRequestId()
                            ));
        }

        Item item = ItemMapper.toItem(itemDto, owner, request);

        return ItemMapper.toItemDto(itemRepository.save(item));
    }

    @Override
    @Transactional
    public ItemDto update(Long userId, Long itemId, ItemDto itemDto) {
        getUser(userId);

        Item item = getItem(itemId);

        if (!item.getOwner().getId().equals(userId)) {
            throw new NotFoundException(
                    "Вещь не принадлежит пользователю"
            );
        }

        if (itemDto.getName() != null) {
            item.setName(itemDto.getName());
        }

        if (itemDto.getDescription() != null) {
            item.setDescription(itemDto.getDescription());
        }

        if (itemDto.getAvailable() != null) {
            item.setAvailable(itemDto.getAvailable());
        }

        return ItemMapper.toItemDto(itemRepository.save(item));
    }

    @Override
    public ItemDetailsDto findById(Long userId, Long itemId) {
        Item item = getItem(itemId);

        return getItemDetails(item, userId, LocalDateTime.now());
    }


    @Override
    public List<ItemDetailsDto> findAllByOwnerId(Long userId) {
        getUser(userId);

        List<Item> items = itemRepository.findAllByOwnerIdOrderByIdAsc(userId);

        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = items.stream()
                .map(Item::getId)
                .toList();

        LocalDateTime now = LocalDateTime.now();

        List<Booking> bookings = bookingRepository
                .findAllByItemIdInAndStatusOrderByStartAsc(
                        itemIds, BookingStatus.APPROVED
                );

        Map<Long, BookingShortDto> lastBookings = new HashMap<>();
        Map<Long, BookingShortDto> nextBookings = new HashMap<>();

        for (Booking booking : bookings) {
            Long itemId = booking.getItem().getId();

            BookingShortDto bookingDto =
                    BookingMapper.toBookingShortDto(booking);

            if (!booking.getStart().isAfter(now)) {
                lastBookings.put(itemId, bookingDto);
            } else {
                nextBookings.putIfAbsent(itemId, bookingDto);
            }
        }

        Map<Long, List<CommentDto>> comments = commentRepository
                .findAllByItemIdInOrderByCreatedDesc(itemIds)
                .stream()
                .collect(Collectors.groupingBy(
                        comment -> comment.getItem().getId(),
                        Collectors.mapping(
                                CommentMapper::toCommentDto,
                                Collectors.toList()
                        )
                ));

        return items.stream()
                .map(item -> ItemMapper.toItemDetailsDto(
                        item,
                        lastBookings.get(item.getId()),
                        nextBookings.get(item.getId()),
                        comments.getOrDefault(item.getId(), List.of())
                ))
                .toList();
    }

    @Override
    public List<ItemDto> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        return itemRepository.search(text).stream()
                .map(ItemMapper::toItemDto)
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

    private ItemDetailsDto getItemDetails(
            Item item, Long userId, LocalDateTime now) {

        BookingShortDto lastBooking = null;
        BookingShortDto nextBooking = null;

        if (item.getOwner().getId().equals(userId)) {
            lastBooking = bookingRepository
                    .findFirstByItemIdAndStatusAndStartLessThanEqualOrderByStartDesc(
                            item.getId(), BookingStatus.APPROVED, now
                    )
                    .map(BookingMapper::toBookingShortDto)
                    .orElse(null);

            nextBooking = bookingRepository
                    .findFirstByItemIdAndStatusAndStartAfterOrderByStartAsc(
                            item.getId(), BookingStatus.APPROVED, now
                    )
                    .map(BookingMapper::toBookingShortDto)
                    .orElse(null);
        }

        List<CommentDto> comments = commentRepository
                .findAllByItemIdOrderByCreatedDesc(item.getId())
                .stream()
                .map(CommentMapper::toCommentDto)
                .toList();

        return ItemMapper.toItemDetailsDto(
                item, lastBooking, nextBooking, comments
        );
    }

    @Override
    @Transactional
    public CommentDto addComment(Long userId, Long itemId,
                                 CommentDto commentDto) {
        User author = getUser(userId);
        Item item = getItem(itemId);

        boolean hasCompletedBooking = bookingRepository
                .existsByItemIdAndBookerIdAndStatusAndEndBefore(
                        itemId,
                        userId,
                        BookingStatus.APPROVED,
                        LocalDateTime.now()
                );

        if (!hasCompletedBooking) {
            throw new ValidationException(
                    "Пользователь не завершил аренду этой вещи"
            );
        }

        Comment comment = CommentMapper.toComment(
                commentDto, item, author
        );

        return CommentMapper.toCommentDto(
                commentRepository.save(comment)
        );
    }
}

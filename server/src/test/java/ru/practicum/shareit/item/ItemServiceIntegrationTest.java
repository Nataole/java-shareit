package ru.practicum.shareit.item;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class ItemServiceIntegrationTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private UserDto owner;
    private UserDto booker;

    @BeforeEach
    void setUp() {
        owner = userService.create(
                new UserDto(null, "Иван", "owner@example.com")
        );

        booker = userService.create(
                new UserDto(null, "Пётр", "booker@example.com")
        );
    }

    @Test
    void shouldCreateAndSaveItem() {
        ItemDto created = createItem();

        flushAndClear();

        assertNotNull(created.getId());

        Item saved = itemRepository.findById(created.getId())
                .orElseThrow();

        assertEquals("Дрель", saved.getName());
        assertEquals(owner.getId(), saved.getOwner().getId());
        assertTrue(saved.isAvailable());
    }

    @Test
    void shouldUpdateSavedItem() {
        ItemDto created = createItem();

        itemService.update(
                owner.getId(),
                created.getId(),
                new ItemDto(null, "Новая дрель", null, false, null)
        );

        flushAndClear();

        Item saved = itemRepository.findById(created.getId())
                .orElseThrow();

        assertEquals("Новая дрель", saved.getName());
        assertEquals(false, saved.isAvailable());
        assertEquals("Ударная дрель", saved.getDescription());
    }

    @Test
    void shouldFindSavedItem() {
        ItemDto created = createItem();

        flushAndClear();

        ItemDetailsDto result = itemService.findById(
                booker.getId(), created.getId()
        );

        assertEquals(created.getId(), result.getId());
        assertEquals("Дрель", result.getName());
    }

    @Test
    void shouldFindOnlyOwnerItems() {
        ItemDto ownItem = createItem();

        itemService.create(
                booker.getId(),
                new ItemDto(null, "Молоток", "Описание", true, null)
        );

        flushAndClear();

        List<ItemDetailsDto> items =
                itemService.findAllByOwnerId(owner.getId());

        assertEquals(1, items.size());
        assertEquals(ownItem.getId(), items.getFirst().getId());
    }

    @Test
    void shouldSearchOnlyAvailableItems() {
        ItemDto availableItem = createItem();

        ItemDto unavailableItem = itemService.create(
                owner.getId(),
                new ItemDto(
                        null, "Дрель 2", "Описание", false, null
                )
        );

        flushAndClear();

        List<ItemDto> result = itemService.search("ДРЕЛЬ");

        assertTrue(result.stream().anyMatch(
                dto -> dto.getId().equals(availableItem.getId())
        ));

        assertTrue(result.stream().noneMatch(
                dto -> dto.getId().equals(unavailableItem.getId())
        ));
    }

    @Test
    void shouldSaveCommentAfterCompletedBooking() {
        ItemDto created = createItem();

        Item savedItem = itemRepository.findById(created.getId())
                .orElseThrow();

        User savedBooker = userRepository.findById(booker.getId())
                .orElseThrow();

        LocalDateTime start = LocalDateTime.now().minusDays(3);
        LocalDateTime end = LocalDateTime.now().minusDays(2);

        bookingRepository.save(new Booking(
                null,
                start,
                end,
                savedItem,
                savedBooker,
                BookingStatus.APPROVED
        ));

        flushAndClear();

        CommentDto comment = itemService.addComment(
                booker.getId(),
                created.getId(),
                new CommentDto(null, "Отличная дрель", null, null)
        );

        flushAndClear();

        ItemDetailsDto details = itemService.findById(
                owner.getId(), created.getId()
        );

        assertNotNull(comment.getId());
        assertEquals(1, details.getComments().size());

        CommentDto saved = details.getComments().getFirst();

        assertEquals("Отличная дрель", saved.getText());
        assertEquals("Пётр", saved.getAuthorName());
        assertNotNull(saved.getCreated());
    }

    private ItemDto createItem() {
        return itemService.create(
                owner.getId(),
                new ItemDto(
                        null, "Дрель", "Ударная дрель", true, null
                )
        );
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}

package ru.practicum.shareit.item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
public class ItemControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemService itemService;

    private ItemDto itemDto;
    private ItemDetailsDto detailsDto;

    @BeforeEach
    void setUp() {
        itemDto = new ItemDto(
                1L, "Дрель", "Ударная дрель", true, null
        );

        detailsDto = new ItemDetailsDto(
                1L, "Дрель", "Ударная дрель",
                true, null, null, null, List.of()
        );
    }

    @Test
    void shouldCreateItem() throws Exception {
        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenReturn(itemDto);

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\","
                                + "\"description\":\"Ударная дрель\","
                                + "\"available\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void shouldUpdateItem() throws Exception {
        itemDto.setName("Новая дрель");

        when(itemService.update(
                eq(1L), eq(1L), any(ItemDto.class)
        )).thenReturn(itemDto);

        mockMvc.perform(patch("/items/1")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Новая дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новая дрель"));
    }

    @Test
    void shouldFindItemById() throws Exception {
        when(itemService.findById(1L, 1L))
                .thenReturn(detailsDto);

        mockMvc.perform(get("/items/1")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Дрель"));
    }

    @Test
    void shouldFindItemWithoutUserHeader() throws Exception {
        when(itemService.findById(null, 1L))
                .thenReturn(detailsDto);

        mockMvc.perform(get("/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(itemService).findById(null, 1L);
    }

    @Test
    void shouldFindAllOwnerItems() throws Exception {
        when(itemService.findAllByOwnerId(1L))
                .thenReturn(List.of(detailsDto));

        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Дрель"));
    }

    @Test
    void shouldSearchItems() throws Exception {
        when(itemService.search("дрель"))
                .thenReturn(List.of(itemDto));

        mockMvc.perform(get("/items/search")
                        .param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldAddComment() throws Exception {
        CommentDto comment = new CommentDto(
                1L, "Отличная вещь", "Пётр", LocalDateTime.now()
        );

        when(itemService.addComment(
                eq(2L), eq(1L), any(CommentDto.class)
        )).thenReturn(comment);

        mockMvc.perform(post("/items/1/comment")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Отличная вещь\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.text").value("Отличная вещь"))
                .andExpect(jsonPath("$.authorName").value("Пётр"));
    }

    @Test
    void shouldReturnNotFound() throws Exception {
        when(itemService.findById(1L, 99L))
                .thenThrow(new NotFoundException("Вещь не найдена"));

        mockMvc.perform(get("/items/99")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectCommentWithoutBooking() throws Exception {
        when(itemService.addComment(
                eq(2L), eq(1L), any(CommentDto.class)
        )).thenThrow(new ValidationException(
                "Пользователь не завершил аренду"
        ));

        mockMvc.perform(post("/items/1/comment")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Комментарий\"}"))
                .andExpect(status().isBadRequest());
    }
}


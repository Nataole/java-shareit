package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemCreateDto;
import ru.practicum.shareit.item.dto.ItemUpdateDto;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    private ItemClient itemClient;

    @Test
    void shouldForwardCreateRequest() throws Exception {
        when(itemClient.create(eq(1L), any(ItemCreateDto.class)))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\","
                                + "\"description\":\"Описание\","
                                + "\"available\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(itemClient).create(eq(1L), any(ItemCreateDto.class));
    }

    @Test
    void shouldForwardUpdateRequest() throws Exception {
        when(itemClient.update(
                eq(1L), eq(1L), any(ItemUpdateDto.class)
        )).thenReturn(ResponseEntity.ok(
                Map.of("id", 1, "name", "Новая дрель")
        ));

        mockMvc.perform(patch("/items/1")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Новая дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новая дрель"));
    }

    @Test
    void shouldForwardGetItemRequest() throws Exception {
        when(itemClient.findById(1L, 1L))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(get("/items/1")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(itemClient).findById(1L, 1L);
    }

    @Test
    void shouldForwardGetItemWithoutHeader() throws Exception {
        when(itemClient.findById(null, 1L))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(get("/items/1"))
                .andExpect(status().isOk());

        verify(itemClient).findById(null, 1L);
    }

    @Test
    void shouldForwardGetOwnerItemsRequest() throws Exception {
        when(itemClient.findAll(1L))
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldForwardSearchRequest() throws Exception {
        when(itemClient.search("дрель"))
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/items/search")
                        .param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Дрель"));

        verify(itemClient).search("дрель");
    }

    @Test
    void shouldForwardCommentRequest() throws Exception {
        when(itemClient.addComment(
                eq(2L), eq(1L), any(CommentDto.class)
        )).thenReturn(ResponseEntity.ok(
                Map.of("id", 1, "text", "Отличная вещь")
        ));

        mockMvc.perform(post("/items/1/comment")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Отличная вещь\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Отличная вещь"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"\",\"description\":\"Описание\",\"available\":true}",
            "{\"name\":\"Дрель\",\"description\":\"   \",\"available\":true}",
            "{\"name\":\"Дрель\",\"description\":\"Описание\"}",
            "{\"name\":\"Дрель\",\"description\":\"Описание\",\"available\":true,\"requestId\":-1}",
            "{\"description\":\"Описание\",\"available\":true}"
    })
    void shouldRejectInvalidCreateRequest(String body)
            throws Exception {

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectBlankNameOnUpdate() throws Exception {
        mockMvc.perform(patch("/items/1")
                        .header(USER_ID_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectEmptyComment() throws Exception {
        mockMvc.perform(post("/items/1/comment")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectNegativeItemId() throws Exception {
        mockMvc.perform(get("/items/-1")
                        .header(USER_ID_HEADER, 1))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectNegativeUserId() throws Exception {
        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, -1))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectMissingRequiredHeader() throws Exception {
        mockMvc.perform(get("/items"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    private Map<String, Object> createResponse() {
        return Map.of(
                "id", 1,
                "name", "Дрель",
                "description", "Описание",
                "available", true
        );
    }
}

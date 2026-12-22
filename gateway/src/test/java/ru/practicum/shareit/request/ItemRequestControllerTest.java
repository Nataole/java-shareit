package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.ResponseEntity;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
public class ItemRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemRequestClient itemRequestClient;

    @Test
    void shouldRejectEmptyDescription() throws Exception {
        mockMvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestClient);
    }

    @Test
    void shouldForwardCreateRequest() throws Exception {
        when(itemRequestClient.create(
                eq(1L), any(ItemRequestCreateDto.class)
        )).thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"));

        verify(itemRequestClient).create(
                eq(1L), any(ItemRequestCreateDto.class)
        );
    }

    @Test
    void shouldForwardOwnRequests() throws Exception {
        when(itemRequestClient.findAllByRequestorId(1L))
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/requests")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));

        verify(itemRequestClient).findAllByRequestorId(1L);
    }

    @Test
    void shouldForwardOtherUsersRequests() throws Exception {
        when(itemRequestClient.findAllByOtherUsers(2L))
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/requests/all")
                        .header("X-Sharer-User-Id", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(itemRequestClient).findAllByOtherUsers(2L);
    }

    @Test
    void shouldForwardRequestById() throws Exception {
        when(itemRequestClient.findById(2L, 1L))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(get("/requests/1")
                        .header("X-Sharer-User-Id", 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(itemRequestClient).findById(2L, 1L);
    }

    @Test
    void shouldRejectBlankDescription() throws Exception {
        mockMvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestClient);
    }

    @Test
    void shouldRejectNegativeRequestId() throws Exception {
        mockMvc.perform(get("/requests/-1")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestClient);
    }

    @Test
    void shouldRejectNegativeUserId() throws Exception {
        mockMvc.perform(get("/requests")
                        .header("X-Sharer-User-Id", -1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestClient);
    }

    private Map<String, Object> createResponse() {
        return Map.of(
                "id", 1,
                "description", "Нужна дрель",
                "created", "2026-12-23T12:00:00",
                "items", List.of()
        );

    }
}


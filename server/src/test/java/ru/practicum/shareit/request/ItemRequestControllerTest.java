package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
public class ItemRequestControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemRequestService itemRequestService;

    private final ItemRequestDto requestDto = new ItemRequestDto(
            1L,
            "Нужна дрель",
            LocalDateTime.of(2026, 12, 20, 12, 0),
            List.of()
    );

    @Test
    void shouldCreateRequest() throws Exception {
        when(itemRequestService.create(
                eq(1L), any(ItemRequestCreateDto.class)))
                .thenReturn(requestDto);

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.created").exists())
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void shouldFindOwnRequests() throws Exception {
        when(itemRequestService.findAllByRequestorId(1L))
                .thenReturn(List.of(requestDto));

        mockMvc.perform(get("/requests")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldFindOtherUsersRequests() throws Exception {
        when(itemRequestService.findAllByOtherUsers(2L))
                .thenReturn(List.of(requestDto));

        mockMvc.perform(get("/requests/all")
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description")
                        .value("Нужна дрель"));
    }

    @Test
    void shouldFindRequestById() throws Exception {
        when(itemRequestService.findById(1L, 1L))
                .thenReturn(requestDto);

        mockMvc.perform(get("/requests/1")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"));
    }

    @Test
    void shouldReturnNotFound() throws Exception {
        when(itemRequestService.findById(1L, 99L))
                .thenThrow(new NotFoundException("Запрос не найден"));

        mockMvc.perform(get("/requests/99")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound());
    }
}

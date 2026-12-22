package ru.practicum.shareit.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.user.dto.UserCreateDto;
import ru.practicum.shareit.user.dto.UserUpdateDto;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserClient userClient;

    @Test
    void shouldForwardValidCreateRequest() throws Exception {
        when(userClient.create(any(UserCreateDto.class)))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Иван\","
                                + "\"email\":\"ivan@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Иван"));

        verify(userClient).create(any(UserCreateDto.class));
    }

    @Test
    void shouldForwardValidUpdateRequest() throws Exception {
        when(userClient.update(eq(1L), any(UserUpdateDto.class)))
                .thenReturn(ResponseEntity.ok(
                        Map.of("id", 1, "name", "Пётр")
                ));

        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Пётр\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Пётр"));

        verify(userClient).update(eq(1L), any(UserUpdateDto.class));
    }

    @Test
    void shouldForwardGetUserRequest() throws Exception {
        when(userClient.findById(1L))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userClient).findById(1L);
    }

    @Test
    void shouldForwardGetUsersRequest() throws Exception {
        when(userClient.findAll())
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(userClient).findAll();
    }

    @Test
    void shouldForwardDeleteRequest() throws Exception {
        when(userClient.deleteUser(1L))
                .thenReturn(ResponseEntity.ok().build());

        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isOk());

        verify(userClient).deleteUser(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"Иван\",\"email\":\"incorrect-email\"}",
            "{\"name\":\"\",\"email\":\"ivan@example.com\"}",
            "{\"name\":\"   \",\"email\":\"ivan@example.com\"}",
            "{\"name\":\"Иван\"}",
            "{\"email\":\"ivan@example.com\"}"
    })
    void shouldRejectInvalidCreateRequest(String body)
            throws Exception {

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void shouldRejectBlankNameOnUpdate() throws Exception {
        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void shouldRejectNegativeUserId() throws Exception {
        mockMvc.perform(get("/users/-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void shouldReturnConflictFromServer() throws Exception {
        when(userClient.create(any(UserCreateDto.class)))
                .thenReturn(ResponseEntity.status(409)
                        .body(Map.of("error", "Email уже используется")));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Иван\","
                                + "\"email\":\"ivan@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Email уже используется"));
    }

    private Map<String, Object> createResponse() {
        return Map.of(
                "id", 1,
                "name", "Иван",
                "email", "ivan@example.com"
        );
    }
}

package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;
import ru.practicum.shareit.booking.dto.BookingState;

import java.time.LocalDateTime;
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

@WebMvcTest(BookingController.class)
public class BookingControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingClient bookingClient;

    @Test
    void shouldForwardValidBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        when(bookingClient.bookItem(
                eq(2L), any(BookItemRequestDto.class)
        )).thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, start, start.plusHours(2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"));

        verify(bookingClient).bookItem(
                eq(2L), any(BookItemRequestDto.class)
        );
    }

    @Test
    void shouldForwardApproval() throws Exception {
        when(bookingClient.approve(1L, 1L, true))
                .thenReturn(ResponseEntity.ok(
                        Map.of("id", 1, "status", "APPROVED")
                ));

        mockMvc.perform(patch("/bookings/1")
                        .header(USER_ID_HEADER, 1)
                        .param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void shouldForwardGetBookingRequest() throws Exception {
        when(bookingClient.getBooking(2L, 1L))
                .thenReturn(ResponseEntity.ok(createResponse()));

        mockMvc.perform(get("/bookings/1")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void shouldForwardBookerBookingsRequest() throws Exception {
        when(bookingClient.getBookings(2L, BookingState.ALL))
                .thenReturn(ResponseEntity.ok(
                        List.of(createResponse())
                ));

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldForwardOwnerBookingsRequest() throws Exception {
        when(bookingClient.getOwnerBookings(
                1L, BookingState.WAITING
        )).thenReturn(ResponseEntity.ok(
                List.of(createResponse())
        ));

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("WAITING"));
    }

    @Test
    void shouldRejectEndBeforeStart() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, start, start.minusHours(1))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectEqualStartAndEnd() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, start, start)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectPastStart() throws Exception {
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now().plusDays(1);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, start, end)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectMissingDates() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectNegativeItemId() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(-1L, start, start.plusHours(2))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectUnknownState() throws Exception {
        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectNegativeBookingId() throws Exception {
        mockMvc.perform(get("/bookings/-1")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void shouldRejectNegativeUserId() throws Exception {
        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, -1))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    private Map<String, Object> createResponse() {
        return Map.of("id", 1, "status", "WAITING");
    }

    private String createBody(
            Long itemId, LocalDateTime start, LocalDateTime end) {

        return "{\"itemId\":" + itemId
                + ",\"start\":\"" + start
                + "\",\"end\":\"" + end + "\"}";
    }
}

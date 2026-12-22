package ru.practicum.shareit.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.UserDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private BookingService bookingService;

    private BookingDto bookingDto;

    @BeforeEach
    void setUp() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);

        bookingDto = new BookingDto(
                1L,
                start,
                start.plusHours(2),
                new ItemDto(
                        1L, "Дрель", "Ударная дрель", true, null
                ),
                new UserDto(2L, "Пётр", "petr@example.com"),
                BookingStatus.WAITING
        );
    }

    @Test
    void shouldCreateBooking() throws Exception {
        when(bookingService.create(
                eq(2L), any(BookingRequestDto.class)
        )).thenReturn(bookingDto);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":1,"
                                + "\"start\":\"" + bookingDto.getStart() + "\","
                                + "\"end\":\"" + bookingDto.getEnd() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.item.id").value(1))
                .andExpect(jsonPath("$.booker.id").value(2));
    }

    @Test
    void shouldApproveBooking() throws Exception {
        bookingDto.setStatus(BookingStatus.APPROVED);

        when(bookingService.approve(1L, 1L, true))
                .thenReturn(bookingDto);

        mockMvc.perform(patch("/bookings/1")
                        .header(USER_ID_HEADER, 1)
                        .param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void shouldRejectBooking() throws Exception {
        bookingDto.setStatus(BookingStatus.REJECTED);

        when(bookingService.approve(1L, 1L, false))
                .thenReturn(bookingDto);

        mockMvc.perform(patch("/bookings/1")
                        .header(USER_ID_HEADER, 1)
                        .param("approved", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void shouldFindBookingById() throws Exception {
        when(bookingService.findById(2L, 1L))
                .thenReturn(bookingDto);

        mockMvc.perform(get("/bookings/1")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.booker.id").value(2));
    }

    @Test
    void shouldFindAllBookerBookings() throws Exception {
        when(bookingService.findAllByBookerId(2L, BookingState.ALL))
                .thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldFindOwnerBookingsByState() throws Exception {
        when(bookingService.findAllByOwnerId(
                1L, BookingState.WAITING
        )).thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1)
                        .param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("WAITING"));
    }

    @Test
    void shouldRejectUnknownState() throws Exception {
        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2)
                        .param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldReturnNotFound() throws Exception {
        when(bookingService.findById(2L, 99L))
                .thenThrow(new NotFoundException(
                        "Бронирование не найдено"
                ));

        mockMvc.perform(get("/bookings/99")
                        .header(USER_ID_HEADER, 2))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnForbidden() throws Exception {
        when(bookingService.approve(2L, 1L, true))
                .thenThrow(new ForbiddenException(
                        "Недостаточно прав"
                ));

        mockMvc.perform(patch("/bookings/1")
                        .header(USER_ID_HEADER, 2)
                        .param("approved", "true"))
                .andExpect(status().isForbidden());
    }
}

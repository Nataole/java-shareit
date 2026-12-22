package ru.practicum.shareit.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.UserDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
public class BookingDtoJsonTest {

    @Autowired
    private JacksonTester<BookingDto> json;

    @Test
    void shouldSerializeBookingWithNestedObjects() throws Exception {
        BookingDto dto = new BookingDto(
                1L,
                LocalDateTime.of(2030, 1, 2, 10, 15, 30),
                LocalDateTime.of(2030, 1, 2, 12, 15, 30),
                new ItemDto(
                        2L, "Дрель", "Ударная дрель", true, null
                ),
                new UserDto(
                        3L, "Иван", "ivan@example.com"
                ),
                BookingStatus.APPROVED
        );

        var result = json.write(dto);

        assertThat(result)
                .extractingJsonPathNumberValue("$.id")
                .isEqualTo(1);

        assertThat(result)
                .extractingJsonPathStringValue("$.status")
                .isEqualTo("APPROVED");

        assertThat(result)
                .extractingJsonPathStringValue("$.item.name")
                .isEqualTo("Дрель");

        assertThat(result)
                .extractingJsonPathStringValue("$.booker.name")
                .isEqualTo("Иван");

        assertThat(result)
                .extractingJsonPathStringValue("$.start")
                .isEqualTo("2030-01-02T10:15:30");
    }

    @Test
    void shouldDeserializeBookingWithNestedObjects() throws Exception {
        String content = "{\"id\":1,"
                + "\"start\":\"2030-01-02T10:15:30\","
                + "\"end\":\"2030-01-02T12:15:30\","
                + "\"item\":{\"id\":2,\"name\":\"Дрель\"},"
                + "\"booker\":{\"id\":3,\"name\":\"Иван\"},"
                + "\"status\":\"APPROVED\"}";

        BookingDto dto = json.parseObject(content);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(dto.getItem().getId()).isEqualTo(2L);
        assertThat(dto.getItem().getName()).isEqualTo("Дрель");
        assertThat(dto.getBooker().getId()).isEqualTo(3L);
        assertThat(dto.getBooker().getName()).isEqualTo("Иван");

        assertThat(dto.getEnd()).isEqualTo(
                LocalDateTime.of(2030, 1, 2, 12, 15, 30)
        );
    }
}

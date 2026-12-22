package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
public class BookItemRequestDtoJsonTest {

    @Autowired
    private JacksonTester<BookItemRequestDto> json;

    @Test
    void shouldSerializeBookingRequest() throws Exception {
        BookItemRequestDto dto = json.parseObject(
                "{\"itemId\":1,"
                        + "\"start\":\"2030-01-02T10:15:30\","
                        + "\"end\":\"2030-01-02T12:15:30\"}"
        );

        assertThat(json.write(dto))
                .extractingJsonPathNumberValue("$.itemId")
                .isEqualTo(1);

        assertThat(json.write(dto))
                .extractingJsonPathStringValue("$.start")
                .isEqualTo("2030-01-02T10:15:30");

        assertThat(json.write(dto))
                .extractingJsonPathStringValue("$.end")
                .isEqualTo("2030-01-02T12:15:30");

        assertThat(json.write(dto))
                .doesNotHaveJsonPath("$.periodValid");
    }

    @Test
    void shouldDeserializeBookingRequest() throws Exception {
        BookItemRequestDto dto = json.parseObject(
                "{\"itemId\":1,"
                        + "\"start\":\"2030-01-02T10:15:30\","
                        + "\"end\":\"2030-01-02T12:15:30\"}"
        );

        assertThat(dto.getItemId()).isEqualTo(1L);

        assertThat(dto.getStart()).isEqualTo(
                LocalDateTime.of(2030, 1, 2, 10, 15, 30)
        );

        assertThat(dto.getEnd()).isEqualTo(
                LocalDateTime.of(2030, 1, 2, 12, 15, 30)
        );
    }
}

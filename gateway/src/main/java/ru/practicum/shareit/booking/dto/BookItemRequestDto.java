package ru.practicum.shareit.booking.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BookItemRequestDto {

	@NotNull
	@Positive
	private Long itemId;

	@NotNull
	@Future
	private LocalDateTime start;

	@NotNull
	@Future
	private LocalDateTime end;

	@JsonIgnore
	@AssertTrue(message = "Дата окончания должна быть позже даты начала")
	public boolean isPeriodValid() {
		return start == null || end == null || end.isAfter(start);
	}
}

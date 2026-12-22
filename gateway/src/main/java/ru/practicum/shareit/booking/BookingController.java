package ru.practicum.shareit.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PatchMapping;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;
import ru.practicum.shareit.booking.dto.BookingState;



@Controller
@RequestMapping(path = "/bookings")
@RequiredArgsConstructor
@Slf4j
@Validated
public class BookingController {
	private static final String USER_ID_HEADER = "X-Sharer-User-Id";
	private final BookingClient bookingClient;

	@GetMapping
	public ResponseEntity<Object> getBookings(@RequestHeader(USER_ID_HEADER) @Positive long userId,
											  @RequestParam(name = "state", defaultValue = "ALL") String stateParam) {

		BookingState state = BookingState.from(stateParam)
				.orElseThrow(() ->
						new IllegalArgumentException("Unknown state: " + stateParam));

		log.info("Get booking with state {}, userId={}", stateParam, userId);

		return bookingClient.getBookings(userId, state);
	}

	@PostMapping
	public ResponseEntity<Object> bookItem(@RequestHeader(USER_ID_HEADER) @Positive long userId,
			@RequestBody @Valid BookItemRequestDto requestDto) {
		log.info("Creating booking {}, userId={}", requestDto, userId);
		return bookingClient.bookItem(userId, requestDto);
	}

	@GetMapping("/{bookingId}")
	public ResponseEntity<Object> getBooking(@RequestHeader(USER_ID_HEADER) @Positive long userId,
											 @PathVariable("bookingId") @Positive Long bookingId) {
		log.info("Get booking {}, userId={}", bookingId, userId);
		return bookingClient.getBooking(userId, bookingId);
	}

	@PatchMapping("/{bookingId}")
	public ResponseEntity<Object> approve(
			@RequestHeader(USER_ID_HEADER) @Positive long userId,
			@PathVariable("bookingId") @Positive Long bookingId,
			@RequestParam("approved") boolean approved) {

		return bookingClient.approve(userId, bookingId, approved);
	}

	@GetMapping("/owner")
	public ResponseEntity<Object> getOwnerBookings(
			@RequestHeader(USER_ID_HEADER) @Positive long userId,
			@RequestParam(name = "state", defaultValue = "ALL") String stateParam) {

		BookingState state = BookingState.from(stateParam)
				.orElseThrow(() ->
						new IllegalArgumentException("Unknown state: " + stateParam));

		return bookingClient.getOwnerBookings(userId, state);
	}
}

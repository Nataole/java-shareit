package ru.practicum.shareit.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

@Validated
@RestController
@RequestMapping("/requests")
@RequiredArgsConstructor
public class ItemRequestController {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    private final ItemRequestClient itemRequestClient;

    @PostMapping
    public ResponseEntity<Object> create(
            @RequestHeader(USER_ID_HEADER) @Positive Long userId,
            @Valid @RequestBody ItemRequestCreateDto dto) {

        return itemRequestClient.create(userId, dto);
    }

    @GetMapping
    public ResponseEntity<Object> findAllByRequestorId(
            @RequestHeader(USER_ID_HEADER) @Positive Long userId) {

        return itemRequestClient.findAllByRequestorId(userId);
    }

    @GetMapping("/all")
    public ResponseEntity<Object> findAllByOtherUsers(
            @RequestHeader(USER_ID_HEADER) @Positive Long userId) {

        return itemRequestClient.findAllByOtherUsers(userId);
    }

    @GetMapping("/{requestId}")
    public ResponseEntity<Object> findById(
            @RequestHeader(USER_ID_HEADER) @Positive Long userId,
            @PathVariable("requestId") @Positive Long requestId) {

        return itemRequestClient.findById(userId, requestId);
    }
}

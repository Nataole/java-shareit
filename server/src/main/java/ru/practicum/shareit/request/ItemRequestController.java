package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.util.List;

/**
 * TODO Sprint add-item-requests.
 */
@RestController
@RequestMapping(path = "/requests")
@RequiredArgsConstructor
public class ItemRequestController {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    private final ItemRequestService itemRequestService;

    @PostMapping
    public ItemRequestDto create(
            @RequestHeader(USER_ID_HEADER)
            Long userId,
            @RequestBody ItemRequestCreateDto dto) {

        return itemRequestService.create(userId, dto);
    }

    @GetMapping
    public List<ItemRequestDto> findAllByRequestorId(
            @RequestHeader(USER_ID_HEADER) Long userId) {

        return itemRequestService.findAllByRequestorId(userId);
    }

    @GetMapping("/all")
    public List<ItemRequestDto> findAllByOtherUsers(
            @RequestHeader(USER_ID_HEADER) Long userId) {

        return itemRequestService.findAllByOtherUsers(userId);
    }

    @GetMapping("/{requestId}")
    public ItemRequestDto findById(
            @RequestHeader(USER_ID_HEADER) Long userId,
            @PathVariable("requestId") Long requestId) {

        return itemRequestService.findById(userId, requestId);
    }
}

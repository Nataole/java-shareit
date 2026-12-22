package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemMapper;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemResponseDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemRequestServiceImpl implements ItemRequestService  {

    private final ItemRequestRepository itemRequestRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;

    @Override
    @Transactional
    public ItemRequestDto create(Long userId, ItemRequestCreateDto dto) {
        User requestor = getUser(userId);

        ItemRequest request = ItemRequestMapper.toItemRequest(
                dto, requestor
        );

        return ItemRequestMapper.toItemRequestDto(
                itemRequestRepository.save(request),
                List.of()
        );
    }

    @Override
    public List<ItemRequestDto> findAllByRequestorId(Long userId) {
        getUser(userId);

        return toRequestDtos(
                itemRequestRepository
                        .findAllByRequestorIdOrderByCreatedDesc(userId)
        );
    }

    @Override
    public List<ItemRequestDto> findAllByOtherUsers(Long userId) {
        getUser(userId);

        return toRequestDtos(
                itemRequestRepository
                        .findAllByRequestorIdNotOrderByCreatedDesc(userId)
        );
    }

    @Override
    public ItemRequestDto findById(Long userId, Long requestId) {
        getUser(userId);

        ItemRequest request = itemRequestRepository.findById(requestId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Запрос не найден: " + requestId
                        ));

        List<ItemResponseDto> items = itemRepository
                .findAllByRequestId(requestId)
                .stream()
                .map(ItemMapper::toItemResponseDto)
                .toList();

        return ItemRequestMapper.toItemRequestDto(request, items);
    }

    private List<ItemRequestDto> toRequestDtos(
            List<ItemRequest> requests) {

        if (requests.isEmpty()) {
            return List.of();
        }

        List<Long> requestIds = requests.stream()
                .map(ItemRequest::getId)
                .toList();

        Map<Long, List<ItemResponseDto>> itemsByRequestId =
                itemRepository.findAllByRequestIdIn(requestIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                item -> item.getRequest().getId(),
                                Collectors.mapping(
                                        ItemMapper::toItemResponseDto,
                                        Collectors.toList()
                                )
                        ));

        return requests.stream()
                .map(request -> ItemRequestMapper.toItemRequestDto(
                        request,
                        itemsByRequestId.getOrDefault(
                                request.getId(), List.of()
                        )
                ))
                .toList();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Пользователь не найден: " + userId
                        ));
    }
}

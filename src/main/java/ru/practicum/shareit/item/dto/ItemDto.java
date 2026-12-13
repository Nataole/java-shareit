package ru.practicum.shareit.item.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ItemDto {
    private Long id;

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 255)
    private String name;

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 1000)
    private String description;

    private Boolean available;

    private Long requestId;
}

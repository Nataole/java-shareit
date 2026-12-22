package ru.practicum.shareit.user.dto;

import jakarta.validation.constraints.Email;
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
public class UserUpdateDto {

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 255)
    private String name;

    @Email
    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 512)
    private String email;
}

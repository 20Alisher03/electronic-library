package com.myapp.bookstore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ReviewRequestDto {
    @NotNull(message = "ID книги обязателен")
    private Long bookId;

    @NotNull(message = "ID пользователя обязателен")
    private Long userId;

    @Min(1) @Max(5)
    private int rating;

    @Size(max = 500, message = "Комментарий слишком длинный")
    private String comment;
}
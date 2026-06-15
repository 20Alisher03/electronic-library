package com.myapp.bookstore.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ReviewResponseDto {
    private Long id;
    private String username; // Чтобы на фронте сразу видеть, кто написал
    private int rating;
    private String comment;
    private LocalDateTime createdAt;
}
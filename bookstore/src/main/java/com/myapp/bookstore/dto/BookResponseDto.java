package com.myapp.bookstore.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookResponseDto {

    private Long id;

    private String title;

    private String author;

    private String genre;

    private String language;

    private String targetAudience;

    private String bookType;

    private Integer year;

    private String imageUrl;

    private String pdfUrl;

    private Double ratings;
}
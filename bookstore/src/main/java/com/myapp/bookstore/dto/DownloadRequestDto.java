package com.myapp.bookstore.dto;

import lombok.Data;

@Data
public class DownloadRequestDto {
    private Long bookId;
    private Long userId;
}
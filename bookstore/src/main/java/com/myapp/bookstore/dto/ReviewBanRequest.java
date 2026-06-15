package com.myapp.bookstore.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewBanRequest {
    private boolean canLeaveReviews;
    private String reviewBanReason;
}
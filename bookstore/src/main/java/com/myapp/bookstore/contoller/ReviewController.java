package com.myapp.bookstore.controller;

import com.myapp.bookstore.dto.ReviewRequestDto;
import com.myapp.bookstore.dto.ReviewResponseDto;
import com.myapp.bookstore.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "http://localhost:5173")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<?> addReview(@Valid @RequestBody ReviewRequestDto reviewRequest) {
        try {
            // Возвращаем созданный отзыв
            return ResponseEntity.ok(reviewService.addReview(reviewRequest));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Этот метод теперь четко соответствует вызову на фронте: /api/reviews/book/{bookId}
    @GetMapping("/book/{bookId}")
    public ResponseEntity<List<ReviewResponseDto>> getReviewsByBook(@PathVariable Long bookId) {
        List<ReviewResponseDto> reviews = reviewService.getReviewsByBookId(bookId);
        return ResponseEntity.ok(reviews);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteReview(@PathVariable Long id) {
        try {
            reviewService.deleteReview(id);
            return ResponseEntity.ok(Map.of("message", "Отзыв удалён"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }
}
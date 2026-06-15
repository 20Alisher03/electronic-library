package com.myapp.bookstore.service;

import com.myapp.bookstore.dto.ReviewRequestDto;
import com.myapp.bookstore.dto.ReviewResponseDto;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.model.Review;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.repository.BookRepository;
import com.myapp.bookstore.repository.ReviewRepository;
import com.myapp.bookstore.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, BookRepository bookRepository, UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReviewResponseDto addReview(ReviewRequestDto dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // ПРОВЕРКА НА БЛОКИРОВКУ ФУНКЦИИ ОТЗЫВОВ
        if (Boolean.FALSE.equals(user.getCanLeaveReviews())) {
            throw new ReviewFeatureBlockedException("Вам заблокирована возможность оставлять отзывы. Причина: " + user.getReviewBanReason());
        }

        Book book = bookRepository.findById(dto.getBookId())
                .orElseThrow(() -> new RuntimeException("Книга не найдена"));

        Review review = Review.builder()
                .book(book)
                .user(user)
                .rating(dto.getRating())
                .comment(dto.getComment())
                .createdAt(LocalDateTime.now())
                .build();

        return mapToResponseDto(reviewRepository.save(review));
    }

    public List<ReviewResponseDto> getReviewsByBookId(Long bookId) {
        return reviewRepository.findByBookId(bookId).stream()
                .map(this::mapToResponseDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteReview(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw new RuntimeException("Отзыв не найден");
        }
        reviewRepository.deleteById(id);
    }

    private ReviewResponseDto mapToResponseDto(Review review) {
        return ReviewResponseDto.builder()
                .id(review.getId())
                .username(review.getUser().getUsername())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }

    @ResponseStatus(value = HttpStatus.BAD_REQUEST)
    public static class ReviewFeatureBlockedException extends RuntimeException {
        public ReviewFeatureBlockedException(String message) {
            super(message);
        }
    }
}
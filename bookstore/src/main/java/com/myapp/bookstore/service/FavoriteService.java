package com.myapp.bookstore.service;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.model.Favorite;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.repository.BookRepository;
import com.myapp.bookstore.repository.FavoriteRepository;
import com.myapp.bookstore.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BookService bookService; // Для маппинга в DTO с рейтингами

    public FavoriteService(FavoriteRepository favoriteRepository, BookRepository bookRepository,
                           UserRepository userRepository, BookService bookService) {
        this.favoriteRepository = favoriteRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.bookService = bookService;
    }

    public List<BookResponseDto> getUserFavorites(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        return favoriteRepository.findByUser(user).stream()
                .map(favorite -> bookService.mapToResponseDto(favorite.getBook()))
                .collect(Collectors.toList());
    }

    @Transactional
    public void addToFavorites(Long userId, Long bookId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new RuntimeException("Книга не найдена"));

        if (favoriteRepository.findByUserAndBook(user, book).isPresent()) {
            throw new RuntimeException("Книга уже в избранном");
        }

        favoriteRepository.save(Favorite.builder().user(user).book(book).build());
    }

    @Transactional
    public void removeFromFavorites(Long userId, Long bookId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new RuntimeException("Книга не найдена"));

        favoriteRepository.deleteByUserAndBook(user, book);
    }
}
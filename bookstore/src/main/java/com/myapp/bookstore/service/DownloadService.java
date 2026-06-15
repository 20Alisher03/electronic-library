package com.myapp.bookstore.service;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.model.Download;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.repository.BookRepository;
import com.myapp.bookstore.repository.DownloadRepository;
import com.myapp.bookstore.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DownloadService {
    private final DownloadRepository downloadRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BookService bookService;

    public DownloadService(DownloadRepository downloadRepository, BookRepository bookRepository,
                           UserRepository userRepository, BookService bookService) {
        this.downloadRepository = downloadRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.bookService = bookService;
    }

    @Transactional
    public BookResponseDto saveDownload(Long bookId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new RuntimeException("Книга не найдена"));

        if (downloadRepository.existsByUserAndBook(user, book)) {
            return bookService.mapToResponseDto(book);
        }

        Download download = Download.builder()
                .user(user)
                .book(book)
                .downloadDate(LocalDateTime.now())
                .build();

        downloadRepository.save(download);
        return bookService.mapToResponseDto(book);
    }

    public List<BookResponseDto> getDownloadsByUserId(Long userId) {
        // Получаем список сущностей Download и мапим вложенные книги в DTO
        return downloadRepository.findByUserIdOrderByDownloadDateDesc(userId).stream()
                .map(download -> bookService.mapToResponseDto(download.getBook()))
                .collect(Collectors.toList());
    }

    // НОВЫЙ МЕТОД: Удаление по паре ID пользователя и ID книги
    @Transactional
    public void deleteByUserIdAndBookId(Long userId, Long bookId) {
        // Сначала проверяем, существует ли такая запись
        List<Download> downloads = downloadRepository.findByUserIdOrderByDownloadDateDesc(userId);

        Download target = downloads.stream()
                .filter(d -> d.getBook().getId().equals(bookId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Запись о скачивании не найдена для данного пользователя и книги"));

        downloadRepository.delete(target);
    }

    @Transactional
    public void deleteDownload(Long downloadId) {
        if (!downloadRepository.existsById(downloadId)) {
            throw new RuntimeException("Запись о скачивании не найдена");
        }
        downloadRepository.deleteById(downloadId);
    }
}
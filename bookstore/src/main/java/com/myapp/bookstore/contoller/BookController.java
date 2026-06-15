package com.myapp.bookstore.controller;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.service.BookService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/books")
@CrossOrigin(origins = "http://localhost:5173")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public List<BookResponseDto> getAllBooks(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String field,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) List<String> genres,
            @RequestParam(required = false) List<String> languages,
            @RequestParam(required = false) List<String> audiences,
            @RequestParam(required = false) List<String> types,
            @RequestParam(required = false) Integer ratings
    ) {
        return bookService.getAllBooks(
                search, field, sort, genres, languages, audiences, types, ratings
        );
    }

    @PostMapping(consumes = {"multipart/form-data"})
    public ResponseEntity<BookResponseDto> addBook(
            @RequestParam String title,
            @RequestParam String author,
            @RequestParam String genre,
            @RequestParam String language,
            @RequestParam String targetAudience,
            @RequestParam String bookType,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) MultipartFile image,
            @RequestParam(required = false) MultipartFile pdf
    ) {
        try {
            Book book = Book.builder()
                    .title(title)
                    .author(author)
                    .genre(genre)
                    .language(language)
                    .targetAudience(targetAudience)
                    .bookType(bookType)
                    .year(year != null && !year.isEmpty() ? Integer.parseInt(year) : null)
                    .build();

            BookResponseDto savedBook = bookService.saveBook(book, image, pdf);
            return ResponseEntity.ok(savedBook);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }

    @PutMapping(value = "/{id}", consumes = {"multipart/form-data"})
    public ResponseEntity<BookResponseDto> updateBook(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam String author,
            @RequestParam String genre,
            @RequestParam String language,
            @RequestParam String targetAudience,
            @RequestParam String bookType,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) MultipartFile image,
            @RequestParam(required = false) MultipartFile pdf
    ) {
        try {
            Book updatedDetails = Book.builder()
                    .title(title)
                    .author(author)
                    .genre(genre)
                    .language(language)
                    .targetAudience(targetAudience)
                    .bookType(bookType)
                    .year(year != null && !year.isEmpty() ? Integer.parseInt(year) : null)
                    .build();

            BookResponseDto updatedBook = bookService.updateBook(id, updatedDetails, image, pdf);
            return ResponseEntity.ok(updatedBook);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.ok("Книга успешно удалена");
    }
}
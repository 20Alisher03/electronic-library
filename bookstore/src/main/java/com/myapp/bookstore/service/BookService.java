package com.myapp.bookstore.service;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.repository.BookRepository;
import com.myapp.bookstore.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BookService {

    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;

    private static final String IMAGE_UPLOAD_DIR = "uploads/images/";
    private static final String PDF_UPLOAD_DIR = "uploads/pdfs/";

    public BookService(BookRepository bookRepository, ReviewRepository reviewRepository) {
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
    }

    // =====================================================
    // GET ALL BOOKS
    // =====================================================
    public List<BookResponseDto> getAllBooks(
            String search, String field, String sort,
            List<String> genres, List<String> languages,
            List<String> audiences, List<String> types,
            Integer ratings
    ) {
        List<Book> books;
        if (search != null && !search.trim().isEmpty()) {
            if ("author".equals(field)) {
                books = bookRepository.findByAuthorContainingIgnoreCase(search);
            } else {
                books = bookRepository.findByTitleContainingIgnoreCase(search);
            }
        } else {
            books = bookRepository.findAll();
        }

        return books.stream()
                .filter(book -> genres == null || genres.isEmpty() || genres.contains(book.getGenre()))
                .filter(book -> languages == null || languages.isEmpty() || languages.contains(book.getLanguage()))
                .filter(book -> audiences == null || audiences.isEmpty() || audiences.contains(book.getTargetAudience()))
                .filter(book -> types == null || types.isEmpty() || types.contains(book.getBookType()))
                .map(this::mapToResponseDto)
                .filter(dto -> ratings == null || Math.round(dto.getRatings()) >= ratings)
                .sorted(getComparator(sort))
                .collect(Collectors.toList());
    }

    // =====================================================
    // SAVE BOOK
    // =====================================================
    public BookResponseDto saveBook(Book book, MultipartFile image, MultipartFile pdf) throws IOException {
        Book savedBook = bookRepository.save(book);
        handleImageUpload(savedBook, image);
        handlePdfUpload(savedBook, pdf);
        savedBook = bookRepository.save(savedBook);
        return mapToResponseDto(savedBook);
    }

    // =====================================================
    // UPDATE BOOK (NEW)
    // =====================================================
    public BookResponseDto updateBook(Long id, Book updatedDetails, MultipartFile image, MultipartFile pdf) throws IOException {
        Book existingBook = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Книга с id " + id + " не найдена"));

        // Обновляем текстовые поля
        existingBook.setTitle(updatedDetails.getTitle());
        existingBook.setAuthor(updatedDetails.getAuthor());
        existingBook.setGenre(updatedDetails.getGenre());
        existingBook.setLanguage(updatedDetails.getLanguage());
        existingBook.setTargetAudience(updatedDetails.getTargetAudience());
        existingBook.setBookType(updatedDetails.getBookType());
        existingBook.setYear(updatedDetails.getYear());

        // Если загружена новая картинка, удаляем старую и сохраняем новую
        if (image != null && !image.isEmpty()) {
            deleteFileOnDisk(existingBook.getImageUrl());
            handleImageUpload(existingBook, image);
        }

        // Если загружен новый PDF, удаляем старый и сохраняем новый
        if (pdf != null && !pdf.isEmpty()) {
            deleteFileOnDisk(existingBook.getPdfUrl());
            handlePdfUpload(existingBook, pdf);
        }

        Book savedBook = bookRepository.save(existingBook);
        return mapToResponseDto(savedBook);
    }

    // =====================================================
    // DELETE BOOK
    // =====================================================
    public void deleteBook(Long id) {
        bookRepository.findById(id).ifPresent(book -> {
            deleteFileOnDisk(book.getImageUrl());
            deleteFileOnDisk(book.getPdfUrl());
            bookRepository.deleteById(id);
        });
    }

    // =====================================================
    // HELPERS FOR FILES
    // =====================================================
    private void handleImageUpload(Book book, MultipartFile image) throws IOException {
        if (image != null && !image.isEmpty()) {
            Path imageUploadPath = Paths.get(IMAGE_UPLOAD_DIR);
            if (!Files.exists(imageUploadPath)) {
                Files.createDirectories(imageUploadPath);
            }
            String imageFileName = "book-image-" + book.getId() + getExtension(image.getOriginalFilename());
            Path imageFilePath = imageUploadPath.resolve(imageFileName);
            Files.copy(image.getInputStream(), imageFilePath, StandardCopyOption.REPLACE_EXISTING);
            book.setImageUrl("/" + IMAGE_UPLOAD_DIR + imageFileName);
        }
    }

    private void handlePdfUpload(Book book, MultipartFile pdf) throws IOException {
        if (pdf != null && !pdf.isEmpty()) {
            Path pdfUploadPath = Paths.get(PDF_UPLOAD_DIR);
            if (!Files.exists(pdfUploadPath)) {
                Files.createDirectories(pdfUploadPath);
            }
            String pdfFileName = "book-pdf-" + book.getId() + ".pdf";
            Path pdfFilePath = pdfUploadPath.resolve(pdfFileName);
            Files.copy(pdf.getInputStream(), pdfFilePath, StandardCopyOption.REPLACE_EXISTING);
            book.setPdfUrl("/" + PDF_UPLOAD_DIR + pdfFileName);
        }
    }

    private void deleteFileOnDisk(String fileUrl) {
        if (fileUrl != null) {
            try {
                Files.deleteIfExists(Paths.get(fileUrl.substring(1)));
            } catch (IOException ignored) {
            }
        }
    }

    // =====================================================
    // MAP TO DTO
    // =====================================================
    public BookResponseDto mapToResponseDto(Book book) {
        Double averageRating = reviewRepository.calculateAverageRatingByBookId(book.getId());

        return BookResponseDto.builder()
                .id(book.getId())
                .title(book.getTitle())
                .author(book.getAuthor())
                .genre(book.getGenre())
                .language(book.getLanguage())
                .targetAudience(book.getTargetAudience())
                .bookType(book.getBookType())
                .year(book.getYear())
                .imageUrl(book.getImageUrl())
                .pdfUrl(book.getPdfUrl())
                .ratings(averageRating != null ? averageRating : 0.0)
                .build();
    }

    // =====================================================
    // SORTING
    // =====================================================
    private Comparator<BookResponseDto> getComparator(String sort) {
        if (sort == null) {
            return Comparator.comparing(BookResponseDto::getId);
        }
        return switch (sort) {
            case "title" -> Comparator.comparing(BookResponseDto::getTitle);
            case "year" -> Comparator.comparing(BookResponseDto::getYear, Comparator.nullsLast(Comparator.naturalOrder()));
            case "-year" -> Comparator.comparing(BookResponseDto::getYear, Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparing(BookResponseDto::getId);
        };
    }

    private String getExtension(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf("."));
        }
        return ".jpg";
    }
}
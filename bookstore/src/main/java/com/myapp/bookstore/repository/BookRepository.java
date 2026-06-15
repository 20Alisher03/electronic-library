package com.myapp.bookstore.repository;

import com.myapp.bookstore.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    // Поиск по названию (игнорируя регистр)
    List<Book> findByTitleContainingIgnoreCase(String title);

    // Поиск по автору (игнорируя регистр)
    List<Book> findByAuthorContainingIgnoreCase(String author);

    @Query("SELECT COUNT(DISTINCT b.genre) FROM Book b")
    long countDistinctGenres();
}
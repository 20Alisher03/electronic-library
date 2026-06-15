package com.myapp.bookstore.repository;

import com.myapp.bookstore.model.Download;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DownloadRepository extends JpaRepository<Download, Long> {
    // Проверка существования по объектам
    boolean existsByUserAndBook(User user, Book book);

    // Поиск истории скачиваний пользователя (новые сверху)
    List<Download> findByUserIdOrderByDownloadDateDesc(Long userId);

    void deleteById(Long id);
}
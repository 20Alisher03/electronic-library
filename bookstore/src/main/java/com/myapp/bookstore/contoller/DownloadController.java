package com.myapp.bookstore.controller;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.dto.DownloadRequestDto;
import com.myapp.bookstore.service.DownloadService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/downloads")
@CrossOrigin(origins = "http://localhost:5173")
public class DownloadController {
    private final DownloadService downloadService;

    public DownloadController(DownloadService downloadService) {
        this.downloadService = downloadService;
    }

    @PostMapping
    public ResponseEntity<?> addDownload(@RequestBody DownloadRequestDto request) {
        try {
            return ResponseEntity.ok(downloadService.saveDownload(request.getBookId(), request.getUserId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<List<BookResponseDto>> getDownloadsByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(downloadService.getDownloadsByUserId(userId));
    }

    // ИСПРАВЛЕНО: Теперь удаляем по конкретной связке Пользователь + Книга
    @DeleteMapping("/user/{userId}/book/{bookId}")
    public ResponseEntity<?> removeDownload(
            @PathVariable Long userId,
            @PathVariable Long bookId) {
        try {
            // Предполагается, что в сервисе есть метод удаления по этим параметрам
            downloadService.deleteByUserIdAndBookId(userId, bookId);
            return ResponseEntity.ok(Map.of("message", "Книга удалена из скачанных"));
        } catch (Exception e) {
            return ResponseEntity.status(404).body(Map.of("error", "Запись не найдена"));
        }
    }
}
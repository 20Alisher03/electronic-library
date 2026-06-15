package com.myapp.bookstore.controller;

import com.myapp.bookstore.dto.BookResponseDto;
import com.myapp.bookstore.service.FavoriteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/favorites")
@CrossOrigin(origins = "http://localhost:5173")
public class FavoriteController {
    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<BookResponseDto>> getUserFavorites(@PathVariable Long userId) {
        return ResponseEntity.ok(favoriteService.getUserFavorites(userId));
    }

    @PostMapping("/{userId}")
    public ResponseEntity<?> addToFavorites(@PathVariable Long userId, @RequestBody Map<String, Long> request) {
        try {
            favoriteService.addToFavorites(userId, request.get("bookId"));
            return ResponseEntity.ok(Map.of("message", "Добавлено в избранное"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{userId}/{bookId}")
    public ResponseEntity<?> removeFromFavorites(@PathVariable Long userId, @PathVariable Long bookId) {
        try {
            favoriteService.removeFromFavorites(userId, bookId);
            return ResponseEntity.ok(Map.of("message", "Удалено из избранного"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
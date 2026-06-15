package com.myapp.bookstore.controller;

import com.myapp.bookstore.dto.LoginRequest;
import com.myapp.bookstore.dto.UserRegistrationDto;
import com.myapp.bookstore.dto.UserResponseDto;
import jakarta.validation.Valid;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.repository.UserRepository;
import com.myapp.bookstore.repository.BookRepository;
import com.myapp.bookstore.repository.AuditLogRepository;
import com.myapp.bookstore.service.UserService;
import com.myapp.bookstore.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class UserController {

    private final UserRepository userRepository;
    private final UserService userService;
    private final BookRepository bookRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;

    public UserController(UserRepository userRepository,
                          UserService userService,
                          BookRepository bookRepository,
                          AuditLogRepository auditLogRepository,
                          AuditService auditService) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.bookRepository = bookRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ResponseEntity<String> home() {
        return ResponseEntity.ok("API Bookstore работает!");
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody UserRegistrationDto registrationDto) {
        try {
            UserResponseDto response = userService.registerUser(registrationDto);
            auditService.log(registrationDto.getUsername(), "Регистрация", "Новый пользователь зарегистрирован");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            User user = userRepository.findByUsernameIgnoreCase(loginRequest.getUsername())
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            if (!userService.checkPassword(loginRequest.getPassword(), user.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Неверный логин или пароль"));
            }

            if (!Boolean.TRUE.equals(user.getIsVerified())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Аккаунт не подтвержден. Пожалуйста, проверьте почту!"));
            }

            auditService.log(user.getUsername(), "Вход", "Успешная авторизация");
            return ResponseEntity.ok(userService.mapToResponseDto(user));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/confirm")
    public ResponseEntity<?> confirmEmail(@RequestParam("token") String token) {
        try {
            UserResponseDto user = userService.verifyUser(token);
            auditService.log(user.getUsername(), "Подтверждение почты", "Email успешно подтвержден");
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("http://localhost:5173/authorization?verified=true&userId=" + user.getId()))
                    .build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("http://localhost:5173/authorization?error=invalid_token"))
                    .build();
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            if (email == null || email.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email обязателен"));
            }
            userService.sendPasswordResetEmail(email);
            return ResponseEntity.ok(Map.of("message", "Если такой email зарегистрирован, письмо отправлено"));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("message", "Если такой email зарегистрирован, письмо отправлено"));
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        try {
            String token = body.get("token");
            String newPassword = body.get("newPassword");
            if (token == null || token.isBlank() || newPassword == null || newPassword.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Токен и новый пароль обязательны"));
            }
            UserResponseDto user = userService.resetPassword(token, newPassword);
            auditService.log(user.getUsername(), "Сброс пароля", "Пароль успешно изменен");
            return ResponseEntity.ok(user);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/profile/{userId}")
    public ResponseEntity<?> getProfile(@PathVariable Long userId) {
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
            return ResponseEntity.ok(userService.mapToResponseDto(user));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/profile/{userId}")
    public ResponseEntity<?> updateProfile(@PathVariable Long userId, @RequestBody User userDetails) {
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            user.setFirstName(userDetails.getFirstName());
            user.setLastName(userDetails.getLastName());
            user.setMiddleName(userDetails.getMiddleName());
            user.setPhone(userDetails.getPhone());
            user.setEmail(userDetails.getEmail());
            user.setBirthDate(userDetails.getBirthDate());

            User updatedUser = userRepository.save(user);
            auditService.log(updatedUser.getUsername(), "Обновление профиля", "Пользователь обновил личные данные");
            return ResponseEntity.ok(userService.mapToResponseDto(updatedUser));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/profile/{userId}/avatar")
    public ResponseEntity<?> uploadAvatar(@PathVariable Long userId, @RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Файл пуст"));
            }

            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Файл не является изображением"));
            }

            String avatarUrl = userService.updateAvatar(userId, file);
            User user = userRepository.findById(userId).orElseThrow();
            auditService.log(user.getUsername(), "Обновление аватара", "Загружен новый аватар");

            return ResponseEntity.ok(Map.of("avatarUrl", avatarUrl, "message", "Аватар обновлен"));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Ошибка при сохранении файла: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    // =========================================================
    // АДМИН-ПАНЕЛЬ: Дашборд, Пользователи, Логи
    // =========================================================

    @GetMapping("/admin/stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBooks", bookRepository.count());
        stats.put("totalUsers", userRepository.count());
        stats.put("totalGenres", bookRepository.countDistinctGenres());
        stats.put("recentLogs", auditLogRepository.findTop10ByOrderByTimestampDesc());
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/admin/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @PatchMapping("/admin/users/{id}/role")
    public ResponseEntity<?> updateUserRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            String newRole = body.get("role");
            if (newRole == null || newRole.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Роль не передана"));
            }

            String oldRole = user.getRole();
            user.setRole(newRole);
            userRepository.save(user);

            auditService.log("Админ", "Смена роли", "Роль пользователя ID " + id + " изменена с " + oldRole + " на " + newRole);

            return ResponseEntity.ok(Map.of("message", "Роль обновлена"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/admin/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            userRepository.deleteById(id);
            auditService.log("Админ", "Удаление пользователя", "Пользователь " + user.getUsername() + " (ID: " + id + ") удален");

            return ResponseEntity.ok(Map.of("message", "Пользователь удален"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/admin/users/{id}/block-reviews")
    public ResponseEntity<?> blockUserReviews(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            String reason = body.get("reason");
            userService.blockReviewFeature(id, reason);
            auditService.log("Админ", "Блокировка отзывов", "Пользователю ID " + id + " запрещено оставлять отзывы. Причина: " + reason);
            return ResponseEntity.ok(Map.of("message", "Возможность оставлять отзывы заблокирована"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/admin/users/{id}/unblock-reviews")
    public ResponseEntity<?> unblockUserReviews(@PathVariable Long id) {
        try {
            userService.unblockReviewFeature(id);
            auditService.log("Админ", "Разблокировка отзывов", "Пользователю ID " + id + " возвращен доступ к отзывам");
            return ResponseEntity.ok(Map.of("message", "Доступ к публикации отзывов восстановлен"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
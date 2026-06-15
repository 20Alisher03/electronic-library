package com.myapp.bookstore.service;

import com.myapp.bookstore.dto.UserRegistrationDto;
import com.myapp.bookstore.dto.UserResponseDto;
import com.myapp.bookstore.model.User;
import com.myapp.bookstore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${upload.avatar.dir}")
    private String avatarUploadDir;

    @Value("${upload.avatar.url-path}")
    private String avatarUrlPath;

    public UserService(UserRepository userRepository, MailService mailService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponseDto registerUser(UserRegistrationDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new RuntimeException("Пользователь с таким логином уже существует");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("Email уже занят");
        }

        String token = UUID.randomUUID().toString();

        User user = User.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .role("USER")
                .verificationToken(token)
                .isVerified(false)
                .canLeaveReviews(true)
                .build();

        User savedUser = userRepository.save(user);
        mailService.sendVerificationEmail(savedUser.getEmail(), token);
        return mapToResponseDto(savedUser);
    }

    public boolean checkPassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public UserResponseDto verifyUser(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new RuntimeException("Неверный или устаревший токен"));
        user.setIsVerified(true);
        user.setVerificationToken(null);
        return mapToResponseDto(userRepository.save(user));
    }

    public void sendPasswordResetEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        userRepository.save(user);

        mailService.sendPasswordResetEmail(user.getEmail(), token);
    }

    public UserResponseDto resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new RuntimeException("Ссылка недействительна или устарела"));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        return mapToResponseDto(userRepository.save(user));
    }

    public String updateAvatar(Long userId, MultipartFile file) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        Path uploadPath = Paths.get(avatarUploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String fileExtension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String fileName = userId + "_avatar_" + System.currentTimeMillis() + "." + fileExtension;

        Path targetLocation = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        String dbAvatarUrl = avatarUrlPath + fileName;
        user.setAvatarUrl(dbAvatarUrl);
        userRepository.save(user);

        return dbAvatarUrl;
    }

    @Transactional
    public void blockReviewFeature(Long userId, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        user.setCanLeaveReviews(false);
        user.setReviewBanReason(reason != null && !reason.isBlank() ? reason : "Нарушение правил публикации отзывов");
        userRepository.save(user);
    }

    @Transactional
    public void unblockReviewFeature(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        user.setCanLeaveReviews(true);
        user.setReviewBanReason(null);
        userRepository.save(user);
    }

    public UserResponseDto mapToResponseDto(User user) {
        return UserResponseDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .middleName(user.getMiddleName())
                .phone(user.getPhone())
                .birthDate(user.getBirthDate())
                .role(user.getRole() != null ? user.getRole() : "USER")
                .avatarUrl(user.getAvatarUrl())
                .build();
    }
}
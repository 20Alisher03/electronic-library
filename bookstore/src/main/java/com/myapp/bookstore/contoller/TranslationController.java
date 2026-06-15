package com.myapp.bookstore.controller;

import com.myapp.bookstore.service.TranslationService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/translations")
@CrossOrigin(origins = "http://localhost:5173")
public class TranslationController {

    private final TranslationService translationService;

    public TranslationController(TranslationService translationService) {
        this.translationService = translationService;
    }

    @GetMapping
    public Map<String, String> getTranslations(
            @RequestHeader(value = "Accept-Language", defaultValue = "ru") String language) {

        // Берем только код языка (например, из "ru-RU" берем "ru")
        String langCode = language.substring(0, 2).toLowerCase();
        return translationService.getTranslations(langCode);
    }
}
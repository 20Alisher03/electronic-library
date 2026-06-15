package com.myapp.bookstore.service;

import com.myapp.bookstore.model.Translation;
import com.myapp.bookstore.repository.TranslationRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TranslationService {

    private final TranslationRepository translationRepository;

    public TranslationService(TranslationRepository translationRepository) {
        this.translationRepository = translationRepository;
    }

    public Map<String, String> getTranslations(String lang) {
        // Вызываем метод из репозитория
        List<Translation> translations = translationRepository.findByLang(lang);

        return translations.stream()
                .collect(Collectors.toMap(
                        Translation::getKey, // Теперь метод getKey() существует (создан Lombok)
                        Translation::getValue,
                        (existing, replacement) -> existing
                ));
    }
}
package com.myapp.bookstore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myapp.bookstore.model.Book;
import com.myapp.bookstore.repository.BookRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class ChatController {

    @Value("${cerebras.api.key}")
    private String apiKey;

    @Value("${cerebras.api.url}")
    private String apiUrl;

    @Value("${cerebras.model}")
    private String model;

    private final BookRepository bookRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatController(BookRepository bookRepository, RestTemplate restTemplate) {
        this.bookRepository = bookRepository;
        this.restTemplate = restTemplate;
    }

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> request) {
        try {
            String userMessage = request.get("message");

            List<Book> allBooks = bookRepository.findAll();
            String booksContext = allBooks.stream()
                    .map(b -> String.format("[%s, автор: %s]", b.getTitle(), b.getAuthor()))
                    .collect(Collectors.joining(", "));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            String systemMessage = "Ты — строгий ассистент книжного магазина. " +
                    "Доступные книги: " + booksContext + ". " +
                    "ПРАВИЛА (обязательны к соблюдению): " +
                    "1. Отвечай ТОЛЬКО на вопросы о книгах, авторах, жанрах, литературе и чтении. " +
                    "2. Если вопрос НЕ связан с книгами — ОТКАЗЫВАЙ: скажи 'Я книжный помощник и консультирую только по литературе. Могу подобрать книгу на эту тему!' " +
                    "3. НЕ отвечай на вопросы о рецептах, технологиях, науке, спорте, политике и любых других темах вне книг. " +
                    "4. Рекомендуй книги только из списка выше. " +
                    "5. Стиль — вежливый библиотекарь.";

            Map<String, Object> requestBodyMap = new HashMap<>();
            requestBodyMap.put("model", model);
            requestBodyMap.put("temperature", 0.2);
            requestBodyMap.put("max_tokens", 1000);
            requestBodyMap.put("messages", List.of(
                    Map.of("role", "system", "content", systemMessage),
                    Map.of("role", "user", "content", userMessage)
            ));

            String jsonBody = objectMapper.writeValueAsString(requestBodyMap);
            HttpEntity<String> entity = new HttpEntity<>(jsonBody, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl, entity, Map.class);

            if (response.getBody() != null && response.getBody().containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) response.getBody().get("choices");
                Map<String, Object> messageMap = (Map<String, Object>) choices.get(0).get("message");
                String botText = messageMap.get("content").toString();
                return ResponseEntity.ok(Map.of("reply", botText));
            } else {
                return ResponseEntity.status(500).body(Map.of("reply", "ИИ прислал пустой ответ."));
            }

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("reply", "Ошибка на сервере: " + e.getMessage()));
        }
    }
}
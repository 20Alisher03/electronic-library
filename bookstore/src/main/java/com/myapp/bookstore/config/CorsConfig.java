package com.myapp.bookstore.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // Разрешаем CORS для всех путей, включая /api/ai/**
                .allowedOriginPatterns("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Статика из ресурсов
        registry.addResourceHandler("/library/**")
                .addResourceLocations("classpath:/static/library/");

        // Загрузки (обложки, файлы)
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/");

        // Публичные файлы
        registry.addResourceHandler("/public/**")
                .addResourceLocations("file:public/");
    }
}
package com.myapp.bookstore.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FileStorageConfig implements WebMvcConfigurer {

    @Value("${upload.avatar.dir}")
    private String uploadDir;

    @Value("${upload.avatar.url-path}")
    private String urlPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Все запросы, начинающиеся на /uploads/avatars/**,
        // Spring Boot будет искать в папке на диске ./uploads/avatars/
        registry.addResourceHandler(urlPath + "**")
                .addResourceLocations("file:" + uploadDir);
    }
}
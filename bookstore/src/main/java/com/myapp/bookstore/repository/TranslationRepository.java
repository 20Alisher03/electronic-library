package com.myapp.bookstore.repository;

import com.myapp.bookstore.model.Translation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TranslationRepository extends JpaRepository<Translation, Integer> { // Здесь тоже Integer
    List<Translation> findByLang(String lang);
}
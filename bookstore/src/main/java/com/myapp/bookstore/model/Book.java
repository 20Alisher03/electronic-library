package com.myapp.bookstore.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // =========================================

    @Column(nullable = false)
    private String title;

    private String author;

    // =========================================

    private String genre;

    private String language;

    // =========================================

    @Column(name = "target_audience")
    private String targetAudience;

    @Column(name = "book_type")
    private String bookType;

    // =========================================

    @Column(name = "publish_year")
    private Integer year;

    // =========================================

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "pdf_url")
    private String pdfUrl;
}
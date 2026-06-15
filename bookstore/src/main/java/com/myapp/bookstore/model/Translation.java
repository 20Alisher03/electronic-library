package com.myapp.bookstore.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "translations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Translation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // BIGINT в БД = Long в Java

    @Column(name = "t_key", nullable = false)
    private String key;

    @Column(name = "lang", nullable = false)
    private String lang;

    @Column(nullable = false, length = 1000)
    private String value;
}
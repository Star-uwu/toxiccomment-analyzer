package com.toxiccomment.entity;

import jakarta.persistence.*;

/** Категория токсичности. Создаётся только из реальных ответов модели. */
@Entity
@Table(name = "toxicity_categories")
public class ToxicityCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "category_code", nullable = false, unique = true, length = 64)
    private String code;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(length = 300)
    private String description;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String v) { this.code = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
}

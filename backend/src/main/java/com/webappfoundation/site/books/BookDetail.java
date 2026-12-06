package com.webappfoundation.site.books;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/** Book metadata for a foundation Product (1:1 by productId): author, edition stamp, language, printed MRP. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_book_detail")
public class BookDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, unique = true)
    private Long productId;

    @Column(length = 200)
    private String author;

    @Column(length = 200)
    private String publisher;

    @Column(length = 100)
    private String edition;

    @Column(name = "edition_year")
    private Integer editionYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "book_language", length = 20)
    private BookLanguage language;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "site_book_exam_tag", joinColumns = @JoinColumn(name = "book_detail_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "exam_tag", length = 30)
    @Builder.Default
    private Set<ExamTag> examTags = new LinkedHashSet<>();

    @Column(length = 20)
    private String isbn;

    @Column(precision = 12, scale = 2)
    private BigDecimal mrp;

    @Column(name = "latest_edition", nullable = false)
    @Builder.Default
    private boolean latestEdition = false;

    @Column(name = "is_rare", nullable = false)
    @Builder.Default
    private boolean rare = false;

    private Integer pages;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}

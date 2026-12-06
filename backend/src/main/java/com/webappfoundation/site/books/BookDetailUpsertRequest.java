package com.webappfoundation.site.books;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Admin upsert payload for a product's book metadata. language/examTags accept enum names (or shelf slugs). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookDetailUpsertRequest {
    private String author;
    private String publisher;
    private String edition;
    private Integer editionYear;
    private String language;
    private List<String> examTags;
    private String isbn;
    private BigDecimal mrp;
    private Boolean latestEdition;
    private Boolean rare;
    private Integer pages;
}

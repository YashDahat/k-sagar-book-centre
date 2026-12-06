package com.webappfoundation.site.books;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Book detail page: every BookCard field (unwrapped) plus description, features, pages, isbn and shelves. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookPageDto {
    @JsonUnwrapped
    private BookCardDto card;
    private String description;
    private List<String> features;
    private List<String> images;
    private Integer pages;
    private String isbn;
    private List<String> shelfSlugs;
}

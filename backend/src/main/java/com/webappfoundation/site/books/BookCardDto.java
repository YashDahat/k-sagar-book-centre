package com.webappfoundation.site.books;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Set;

/** A book in lists: Product (price, stock, image) joined with its BookDetail (author, edition, MRP). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookCardDto {
    private Long productId;
    @Builder.Default
    private String itemType = "PRODUCT";
    private String slug;
    private String name;
    private String author;
    private String publisher;
    private String edition;
    private Integer editionYear;
    private BookLanguage language;
    private Set<ExamTag> examTags;
    private BigDecimal price;
    private BigDecimal mrp;
    private boolean latestEdition;
    private boolean rare;
    private String imageUrl;
    private boolean available;
    private boolean cartable;
    private String category;
    private String workflowCode;
}

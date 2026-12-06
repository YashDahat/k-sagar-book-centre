package com.webappfoundation.site.hunts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Staff "add this found title to the catalogue": creates a Product (book-order) + its BookDetail. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductFromHuntRequest {
    private String title;          // required 2–200
    private BigDecimal price;      // required ≥ 0, ≤ mrp
    private BigDecimal mrp;        // optional
    private String shelf;          // optional shelf slug (becomes the product category)
    private String author;
    private String publisher;
    private String edition;
    private Integer editionYear;
    private String language;       // ENGLISH | MARATHI | HINDI | BILINGUAL
    private List<String> examTags;
    private Integer stock;         // 0–9999, default 1
    private String description;
}

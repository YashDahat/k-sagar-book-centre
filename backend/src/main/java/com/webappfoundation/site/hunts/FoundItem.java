package com.webappfoundation.site.hunts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** A title staff found for a hunt; productId/productSlug set when it is in the catalogue ("buy" link). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoundItem {
    private String title;
    private String edition;
    private BigDecimal price;
    private Long productId;
    private String productSlug;
}

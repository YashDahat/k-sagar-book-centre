package com.webappfoundation.site.books;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Admin create/update payload for a shelf. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShelfUpsertRequest {
    private String slug;
    private String nameEn;
    private String nameMr;
    private String intro;
    private Integer sortOrder;
    private Boolean active;
    private List<Long> starterProductIds;
}

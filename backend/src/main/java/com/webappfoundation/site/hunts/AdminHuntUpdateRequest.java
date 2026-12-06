package com.webappfoundation.site.hunts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Staff edit of a hunt: internal note and the list of titles found (replaces the list when present). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminHuntUpdateRequest {
    private String staffNote;
    private List<FoundItem> foundItems;
}

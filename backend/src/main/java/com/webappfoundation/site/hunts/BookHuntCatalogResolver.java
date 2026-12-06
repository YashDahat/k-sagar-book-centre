package com.webappfoundation.site.hunts;

import com.webappfoundation.catalog.CatalogItemResolver;
import com.webappfoundation.dto.CatalogItemDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps a {@link BookHunt} to the universal sellable ({@code itemType="BOOK_HUNT"}, ₹0, not cartable,
 * workflow {@code book-hunt}). Only hunts that are not yet placed (no order) resolve, so a request can be
 * ordered exactly once — by {@code BookHuntService.create}, in the same call that saves it.
 */
@Component
public class BookHuntCatalogResolver implements CatalogItemResolver {

    public static final String ITEM_TYPE = "BOOK_HUNT";
    public static final String WORKFLOW = "book-hunt";

    private final BookHuntRepository bookHuntRepository;

    public BookHuntCatalogResolver(BookHuntRepository bookHuntRepository) {
        this.bookHuntRepository = bookHuntRepository;
    }

    @Override
    public String itemType() {
        return ITEM_TYPE;
    }

    @Override
    public List<CatalogItemDto> resolve(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return bookHuntRepository.findAllById(ids).stream()
                .filter(h -> h.getOrderId() == null && h.getUserId() != null && h.getImportedStatus() == null)
                .map(this::toDto)
                .toList();
    }

    private CatalogItemDto toDto(BookHunt h) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("huntNumber", h.getHuntNumber());
        attrs.put("kind", h.getKind() == null ? null : h.getKind().name());
        String subject = h.getKind() == HuntKind.LIST
                ? (h.getExamOrCourse() != null ? h.getExamOrCourse() + " book list" : "Book list")
                : h.getTitle();
        return CatalogItemDto.builder()
                .itemType(ITEM_TYPE)
                .itemId(h.getId())
                .name("Book hunt " + (h.getHuntNumber() == null ? "" : h.getHuntNumber() + ": ") + (subject == null ? "" : subject))
                .description("We'll look for this for you. Free to request; you only pay if you buy what we find.")
                .price(BigDecimal.ZERO)
                .detailPath("/find-a-book/" + h.getId())
                .category("book-hunt")
                .active(true)
                .cartable(false)
                .workflowCode(WORKFLOW)
                .attributes(attrs)
                .build();
    }
}

package com.webappfoundation.site.studylist;

import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.Product;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.site.books.BookCardDto;
import com.webappfoundation.site.books.BookCatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Per-user study list (favourites) of catalogue books. */
@Service
public class StudyListService {

    private final StudyListItemRepository repository;
    private final ProductRepository productRepository;
    private final BookCatalogService bookCatalogService;

    public StudyListService(StudyListItemRepository repository, ProductRepository productRepository,
                            BookCatalogService bookCatalogService) {
        this.repository = repository;
        this.productRepository = productRepository;
        this.bookCatalogService = bookCatalogService;
    }

    public record StudyListEntry(Long productId, boolean owned, Instant createdAt, BookCardDto book) {}

    @Transactional(readOnly = true)
    public List<StudyListEntry> list(Integer userId) {
        List<StudyListItem> items = repository.findByUserIdOrderByCreatedAtDesc(userId);
        Map<Long, BookCardDto> cards = bookCatalogService.cardsForProductIds(
                items.stream().map(StudyListItem::getProductId).toList()).stream()
                .collect(Collectors.toMap(BookCardDto::getProductId, Function.identity(), (a, b) -> a));
        List<StudyListEntry> out = new ArrayList<>();
        for (StudyListItem i : items) {
            out.add(new StudyListEntry(i.getProductId(), i.isOwned(), i.getCreatedAt(), cards.get(i.getProductId())));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Long> productIds(Integer userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(StudyListItem::getProductId).toList();
    }

    @Transactional
    public StudyListEntry add(Integer userId, Long productId) {
        if (productId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "productId is required");
        }
        Product p = productRepository.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + productId));
        StudyListItem item = repository.findByUserIdAndProductId(userId, productId)
                .orElseGet(() -> repository.save(StudyListItem.builder()
                        .userId(userId).productId(p.getId()).owned(false).createdAt(Instant.now()).build()));
        return toEntry(item);
    }

    @Transactional
    public StudyListEntry setOwned(Integer userId, Long productId, Boolean owned) {
        if (owned == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "owned is required");
        }
        StudyListItem item = repository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("That book is not on your study list"));
        item.setOwned(owned);
        return toEntry(repository.save(item));
    }

    @Transactional
    public void remove(Integer userId, Long productId) {
        repository.findByUserIdAndProductId(userId, productId).ifPresent(repository::delete);
    }

    private StudyListEntry toEntry(StudyListItem i) {
        List<BookCardDto> cards = bookCatalogService.cardsForProductIds(List.of(i.getProductId()));
        return new StudyListEntry(i.getProductId(), i.isOwned(), i.getCreatedAt(), cards.isEmpty() ? null : cards.get(0));
    }
}

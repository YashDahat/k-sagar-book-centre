package com.webappfoundation.site.books;

import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.Product;
import com.webappfoundation.model.ProductVariant;
import com.webappfoundation.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Read model for the book catalogue: joins active foundation Products with their BookDetail and filters. */
@Service
public class BookCatalogService {

    private final ProductRepository productRepository;
    private final BookDetailRepository bookDetailRepository;
    private final ShelfRepository shelfRepository;

    public BookCatalogService(ProductRepository productRepository, BookDetailRepository bookDetailRepository,
                              ShelfRepository shelfRepository) {
        this.productRepository = productRepository;
        this.bookDetailRepository = bookDetailRepository;
        this.shelfRepository = shelfRepository;
    }

    public record FacetCount(String value, long count) {}

    public record Facets(List<FacetCount> authors, List<FacetCount> publishers, List<FacetCount> languages,
                         List<FacetCount> exams) {}

    private record Row(Product product, BookDetail detail) {}

    // ── Search ──

    @Transactional(readOnly = true)
    public PageResult<BookCardDto> search(String shelf, String q, String language, String exam, String author,
                                          String publisher, Boolean latestOnly, Boolean inStock, String sort,
                                          Integer page, Integer size) {
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null || size <= 0 ? 24 : Math.min(size, 100);
        Shelf shelfEntity = null;
        if (shelf != null && !shelf.isBlank()) {
            shelfEntity = shelfRepository.findBySlug(shelf.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Shelf not found: " + shelf));
        }
        BookLanguage lang = BookLanguage.parse(language);
        ExamTag examTag = ExamTag.parse(exam);
        String query = norm(q);
        String authorQ = norm(author);
        String publisherQ = norm(publisher);

        List<Row> rows = new ArrayList<>();
        for (Row r : loadActive()) {
            BookDetail d = r.detail();
            if (shelfEntity != null && !inShelf(shelfEntity, r.product(), d)) continue;
            if (lang != null && (d == null || d.getLanguage() != lang)) continue;
            if (exam != null && !exam.isBlank() && (examTag == null || d == null || !d.getExamTags().contains(examTag))) continue;
            if (authorQ != null && (d == null || !contains(d.getAuthor(), authorQ))) continue;
            if (publisherQ != null && (d == null || !contains(d.getPublisher(), publisherQ))) continue;
            if (Boolean.TRUE.equals(latestOnly) && (d == null || !d.isLatestEdition())) continue;
            if (Boolean.TRUE.equals(inStock) && !isAvailable(r.product())) continue;
            if (query != null && !matchesQuery(r, query)) continue;
            rows.add(r);
        }
        rows.sort(comparator(sort, shelfEntity));
        int from = Math.min(p * s, rows.size());
        int to = Math.min(from + s, rows.size());
        List<BookCardDto> content = rows.subList(from, to).stream().map(r -> toCard(r.product(), r.detail())).toList();
        int totalPages = rows.isEmpty() ? 0 : (int) Math.ceil(rows.size() / (double) s);
        return new PageResult<>(content, p, s, rows.size(), totalPages);
    }

    @Transactional(readOnly = true)
    public BookPageDto getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + slug));
        BookDetail d = bookDetailRepository.findByProductId(product.getId()).orElse(null);
        List<String> shelfSlugs = shelfRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .filter(sh -> inShelf(sh, product, d)).map(Shelf::getSlug).toList();
        return BookPageDto.builder()
                .card(toCard(product, d))
                .description(product.getDescription())
                .features(product.getFeatures())
                .images(product.getImages())
                .pages(d == null ? null : d.getPages())
                .isbn(d == null ? null : d.getIsbn())
                .shelfSlugs(shelfSlugs)
                .build();
    }

    @Transactional(readOnly = true)
    public Facets facets() {
        Map<String, Long> authors = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Long> publishers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Long> languages = new LinkedHashMap<>();
        Map<String, Long> exams = new LinkedHashMap<>();
        for (Row r : loadActive()) {
            BookDetail d = r.detail();
            if (d == null) continue;
            if (d.getAuthor() != null && !d.getAuthor().isBlank()) authors.merge(d.getAuthor().trim(), 1L, Long::sum);
            if (d.getPublisher() != null && !d.getPublisher().isBlank()) publishers.merge(d.getPublisher().trim(), 1L, Long::sum);
            if (d.getLanguage() != null) languages.merge(d.getLanguage().name(), 1L, Long::sum);
            for (ExamTag t : d.getExamTags()) exams.merge(t.name(), 1L, Long::sum);
        }
        return new Facets(toFacet(authors), toFacet(publishers), toFacet(languages), toFacet(exams));
    }

    // ── Shelf helpers (used by ShelfService) ──

    @Transactional(readOnly = true)
    public long countForShelf(Shelf shelf) {
        return loadActive().stream().filter(r -> inShelf(shelf, r.product(), r.detail())).count();
    }

    @Transactional(readOnly = true)
    public List<BookCardDto> starterList(Shelf shelf) {
        return cardsForProductIds(shelf.getStarterProductIds());
    }

    /** Cards for the given product ids, in the given order; inactive/missing products are skipped. */
    @Transactional(readOnly = true)
    public List<BookCardDto> cardsForProductIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        Map<Long, Product> products = productRepository.findByIdIn(ids).stream()
                .filter(Product::isActive)
                .collect(Collectors.toMap(Product::getId, Function.identity(), (a, b) -> a));
        Map<Long, BookDetail> details = bookDetailRepository.findByProductIdIn(products.keySet()).stream()
                .collect(Collectors.toMap(BookDetail::getProductId, Function.identity(), (a, b) -> a));
        List<BookCardDto> out = new ArrayList<>();
        for (Long id : ids) {
            Product p = products.get(id);
            if (p != null) out.add(toCard(p, details.get(id)));
        }
        return out;
    }

    public boolean inShelf(Shelf shelf, Product p, BookDetail d) {
        if (shelf.getSlug().equalsIgnoreCase(p.getCategory())) return true;
        if (shelf.getStarterProductIds() != null && shelf.getStarterProductIds().contains(p.getId())) return true;
        ExamTag tag = ExamTag.fromShelfSlug(shelf.getSlug());
        return tag != null && d != null && d.getExamTags() != null && d.getExamTags().contains(tag);
    }

    public BookCardDto toCard(Product p, BookDetail d) {
        boolean hasVariants = p.getVariants() != null && !p.getVariants().isEmpty();
        boolean available = isAvailable(p);
        return BookCardDto.builder()
                .productId(p.getId())
                .slug(p.getSlug())
                .name(p.getName())
                .author(d == null ? null : d.getAuthor())
                .publisher(d == null ? null : d.getPublisher())
                .edition(d == null ? null : d.getEdition())
                .editionYear(d == null ? null : d.getEditionYear())
                .language(d == null ? null : d.getLanguage())
                .examTags(d == null ? java.util.Set.of() : d.getExamTags())
                .price(p.getPrice())
                .mrp(d == null ? null : d.getMrp())
                .latestEdition(d != null && d.isLatestEdition())
                .rare(d != null && d.isRare())
                .imageUrl(p.getImageUrl())
                .available(available)
                .cartable(available && !hasVariants)
                .category(p.getCategory())
                .workflowCode(p.getWorkflowCode())
                .build();
    }

    public boolean isAvailable(Product p) {
        if (!p.isActive()) return false;
        if (p.getVariants() != null && !p.getVariants().isEmpty()) {
            for (ProductVariant v : p.getVariants()) {
                if (!v.isStockTracked() || left(v.getStock(), v.getReserved()) > 0) return true;
            }
            return false;
        }
        if (!p.isStockTracked() || p.isStockPerBranch()) return true;
        return left(p.getStock(), p.getReserved()) > 0;
    }

    // ── internals ──

    private List<Row> loadActive() {
        List<Product> products = productRepository.findByActiveTrue();
        Map<Long, BookDetail> details = new HashMap<>();
        if (!products.isEmpty()) {
            for (BookDetail d : bookDetailRepository.findByProductIdIn(products.stream().map(Product::getId).toList())) {
                details.put(d.getProductId(), d);
            }
        }
        return products.stream().map(p -> new Row(p, details.get(p.getId()))).toList();
    }

    private Comparator<Row> comparator(String sort, Shelf shelf) {
        Comparator<Row> byName = Comparator.comparing(r -> r.product().getName().toLowerCase(Locale.ROOT));
        String key = sort == null ? "" : sort.trim().toLowerCase(Locale.ROOT);
        switch (key) {
            case "price_asc":
                return Comparator.<Row, BigDecimal>comparing(r -> r.product().getPrice()).thenComparing(byName);
            case "price_desc":
                return Comparator.<Row, BigDecimal>comparing(r -> r.product().getPrice()).reversed().thenComparing(byName);
            case "newest":
                return Comparator.<Row, Integer>comparing(
                        r -> r.detail() == null || r.detail().getEditionYear() == null ? Integer.MIN_VALUE : r.detail().getEditionYear())
                        .reversed()
                        .thenComparing(r -> r.product().getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder()));
            case "title":
                return byName;
            default:
                if (shelf != null && shelf.getStarterProductIds() != null) {
                    List<Long> starter = shelf.getStarterProductIds();
                    return Comparator.<Row, Integer>comparing(r -> {
                        int idx = starter.indexOf(r.product().getId());
                        return idx < 0 ? Integer.MAX_VALUE : idx;
                    }).thenComparing(byName);
                }
                return byName;
        }
    }

    private boolean matchesQuery(Row r, String q) {
        BookDetail d = r.detail();
        return contains(r.product().getName(), q)
                || (d != null && (contains(d.getAuthor(), q) || contains(d.getPublisher(), q)
                || contains(d.getIsbn(), q) || contains(d.getEdition(), q)));
    }

    private static List<FacetCount> toFacet(Map<String, Long> map) {
        return map.entrySet().stream().map(e -> new FacetCount(e.getKey(), e.getValue())).toList();
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String norm(String v) {
        return v == null || v.isBlank() ? null : v.trim().toLowerCase(Locale.ROOT);
    }

    private static int left(Integer stock, Integer reserved) {
        return (stock == null ? 0 : stock) - (reserved == null ? 0 : reserved);
    }

    @SuppressWarnings("unused")
    private static boolean same(Object a, Object b) {
        return Objects.equals(a, b);
    }
}

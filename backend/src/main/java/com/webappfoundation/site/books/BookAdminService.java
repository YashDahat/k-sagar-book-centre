package com.webappfoundation.site.books;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.Product;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.SpreadsheetParser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Admin management of BookDetail rows (one per Product): list, upsert, delete, bulk import — all audited. */
@Service
public class BookAdminService {

    private final ProductRepository productRepository;
    private final BookDetailRepository bookDetailRepository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public BookAdminService(ProductRepository productRepository, BookDetailRepository bookDetailRepository,
                            SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.productRepository = productRepository;
        this.bookDetailRepository = bookDetailRepository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public record AdminBookRow(Long productId, String productName, String productSlug, BigDecimal price,
                               boolean active, String category, String workflowCode, boolean hasDetail,
                               String author, String publisher, String edition, Integer editionYear,
                               BookLanguage language, Set<ExamTag> examTags, String isbn, BigDecimal mrp,
                               boolean latestEdition, boolean rare, Integer pages, Instant updatedAt) {}

    @Transactional(readOnly = true)
    public List<AdminBookRow> list() {
        Map<Long, BookDetail> details = new HashMap<>();
        for (BookDetail d : bookDetailRepository.findAll()) details.put(d.getProductId(), d);
        List<AdminBookRow> out = new ArrayList<>();
        for (Product p : productRepository.findAll()) {
            out.add(toRow(p, details.get(p.getId())));
        }
        out.sort((a, b) -> a.productName().compareToIgnoreCase(b.productName()));
        return out;
    }

    @Transactional
    public AdminBookRow upsert(Long productId, BookDetailUpsertRequest req) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        BookDetail d = bookDetailRepository.findByProductId(productId).orElse(null);
        boolean created = d == null;
        Instant now = Instant.now();
        if (d == null) {
            d = BookDetail.builder().productId(productId).createdAt(now).build();
        }
        applyValidated(d, req, p.getPrice());
        d.setUpdatedAt(now);
        BookDetail saved = bookDetailRepository.save(d);
        auditService.record(created ? "BOOK_DETAIL_CREATED" : "BOOK_DETAIL_UPDATED", "SUCCESS", "BOOK_DETAIL",
                String.valueOf(productId), "product=" + p.getSlug());
        return toRow(p, saved);
    }

    @Transactional
    public void delete(Long productId) {
        BookDetail d = bookDetailRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("No book details for product " + productId));
        bookDetailRepository.delete(d);
        auditService.record("BOOK_DETAIL_DELETED", "SUCCESS", "BOOK_DETAIL", String.valueOf(productId), null);
    }

    /**
     * Columns: productSlug, author, publisher, edition, editionYear, language, examTags (separated by ; or |),
     * isbn, mrp, latestEdition, rare. Upserts the BookDetail of the product with that slug.
     */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            String slug = trim(row.get("productslug"));
            if (slug == null) {
                result.addError(rowNum, "productSlug is required");
                continue;
            }
            Product p = productRepository.findBySlug(slug).orElse(null);
            if (p == null) {
                result.addError(rowNum, "No product with slug '" + slug + "'");
                continue;
            }
            BookDetailUpsertRequest req;
            try {
                req = BookDetailUpsertRequest.builder()
                        .author(trim(row.get("author")))
                        .publisher(trim(row.get("publisher")))
                        .edition(trim(row.get("edition")))
                        .editionYear(parseInt(row.get("edition year") != null ? row.get("edition year") : row.get("edition_year") != null ? row.get("edition_year") : row.get("edition" + "year")))
                        .language(trim(row.get("language")))
                        .examTags(splitTags(row.get("examtags")))
                        .isbn(trim(row.get("isbn")))
                        .mrp(parseDecimal(row.get("mrp")))
                        .latestEdition(truthy(row.get("latestedition")))
                        .rare(truthy(row.get("rare")))
                        .build();
            } catch (NumberFormatException e) {
                result.addError(rowNum, "editionYear and mrp must be numbers");
                continue;
            }
            Instant now = Instant.now();
            BookDetail d = bookDetailRepository.findByProductId(p.getId())
                    .orElse(BookDetail.builder().productId(p.getId()).createdAt(now).build());
            try {
                applyValidated(d, req, p.getPrice());
            } catch (ResponseStatusException e) {
                result.addError(rowNum, e.getReason());
                continue;
            }
            d.setUpdatedAt(now);
            bookDetailRepository.save(d);
            result.setCreated(result.getCreated() + 1);
        }
        auditService.record("BOOK_DETAIL_BULK_IMPORT", "SUCCESS", "BOOK_DETAIL", null,
                "upserted=" + result.getCreated() + " failed=" + result.getFailed());
        return result;
    }

    /** Validates and copies the request onto the entity. Price must not exceed the printed MRP. */
    public void applyValidated(BookDetail d, BookDetailUpsertRequest req, BigDecimal price) {
        if (req == null) throw bad("Request body is required");
        checkLen("author", req.getAuthor(), 200);
        checkLen("publisher", req.getPublisher(), 200);
        checkLen("edition", req.getEdition(), 100);
        int maxYear = Year.now().getValue() + 1;
        if (req.getEditionYear() != null && (req.getEditionYear() < 1800 || req.getEditionYear() > maxYear)) {
            throw bad("editionYear must be between 1800 and " + maxYear);
        }
        BookLanguage language = null;
        if (req.getLanguage() != null && !req.getLanguage().isBlank()) {
            language = BookLanguage.parse(req.getLanguage());
            if (language == null) throw bad("language must be one of ENGLISH, MARATHI, HINDI, BILINGUAL");
        }
        Set<ExamTag> tags = new LinkedHashSet<>();
        if (req.getExamTags() != null) {
            for (String raw : req.getExamTags()) {
                if (raw == null || raw.isBlank()) continue;
                ExamTag t = ExamTag.parse(raw);
                if (t == null) throw bad("Unknown exam tag: " + raw);
                tags.add(t);
            }
        }
        String isbn = null;
        if (req.getIsbn() != null && !req.getIsbn().isBlank()) {
            isbn = req.getIsbn().replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
            if (!isbn.matches("^(\\d{9}[\\dX]|\\d{13})$")) throw bad("isbn must be a 10- or 13-digit ISBN");
        }
        if (req.getMrp() != null) {
            if (req.getMrp().signum() < 0) throw bad("mrp must not be negative");
            if (price != null && price.compareTo(req.getMrp()) > 0) {
                throw bad("Price ₹" + price.toPlainString() + " is above the printed MRP ₹" + req.getMrp().toPlainString()
                        + " — lower the price first");
            }
        }
        if (req.getPages() != null && (req.getPages() < 1 || req.getPages() > 20000)) {
            throw bad("pages must be between 1 and 20000");
        }
        d.setAuthor(trim(req.getAuthor()));
        d.setPublisher(trim(req.getPublisher()));
        d.setEdition(trim(req.getEdition()));
        d.setEditionYear(req.getEditionYear());
        d.setLanguage(language);
        d.setExamTags(tags);
        d.setIsbn(isbn);
        d.setMrp(req.getMrp());
        d.setLatestEdition(Boolean.TRUE.equals(req.getLatestEdition()));
        d.setRare(Boolean.TRUE.equals(req.getRare()));
        d.setPages(req.getPages());
    }

    private AdminBookRow toRow(Product p, BookDetail d) {
        return new AdminBookRow(p.getId(), p.getName(), p.getSlug(), p.getPrice(), p.isActive(), p.getCategory(),
                p.getWorkflowCode(), d != null,
                d == null ? null : d.getAuthor(), d == null ? null : d.getPublisher(),
                d == null ? null : d.getEdition(), d == null ? null : d.getEditionYear(),
                d == null ? null : d.getLanguage(), d == null ? Set.of() : d.getExamTags(),
                d == null ? null : d.getIsbn(), d == null ? null : d.getMrp(),
                d != null && d.isLatestEdition(), d != null && d.isRare(),
                d == null ? null : d.getPages(), d == null ? null : d.getUpdatedAt());
    }

    private static void checkLen(String field, String v, int max) {
        if (v != null && v.trim().length() > max) throw bad(field + " must be at most " + max + " characters");
    }

    private static List<String> splitTags(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split("[;|,]")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static Integer parseInt(String v) {
        if (v == null || v.isBlank()) return null;
        return Integer.parseInt(v.trim());
    }

    private static BigDecimal parseDecimal(String v) {
        if (v == null || v.isBlank()) return null;
        return new BigDecimal(v.trim());
    }

    private static Boolean truthy(String v) {
        if (v == null) return false;
        String s = v.trim().toLowerCase(Locale.ROOT);
        return s.equals("true") || s.equals("1") || s.equals("yes") || s.equals("y");
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static String trim(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }
}

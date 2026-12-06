package com.webappfoundation.site.books;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.SpreadsheetParser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Exam shelves: public browse + admin CRUD, bulk import and audit. */
@Service
public class ShelfService {

    private static final Pattern SLUG = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private final ShelfRepository shelfRepository;
    private final ProductRepository productRepository;
    private final BookCatalogService bookCatalogService;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public ShelfService(ShelfRepository shelfRepository, ProductRepository productRepository,
                        BookCatalogService bookCatalogService, SpreadsheetParser spreadsheetParser,
                        AuditService auditService) {
        this.shelfRepository = shelfRepository;
        this.productRepository = productRepository;
        this.bookCatalogService = bookCatalogService;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public record ShelfSummary(String slug, String nameEn, String nameMr, String intro, int sortOrder, long bookCount) {}

    public record ShelfPage(String slug, String nameEn, String nameMr, String intro, long bookCount,
                            List<BookCardDto> starterList) {}

    // ── Public ──

    @Transactional(readOnly = true)
    public List<ShelfSummary> publicList() {
        return shelfRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(s -> new ShelfSummary(s.getSlug(), s.getNameEn(), s.getNameMr(), s.getIntro(), s.getSortOrder(),
                        bookCatalogService.countForShelf(s)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ShelfPage publicGet(String slug) {
        Shelf s = shelfRepository.findBySlug(slug).filter(Shelf::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found: " + slug));
        return new ShelfPage(s.getSlug(), s.getNameEn(), s.getNameMr(), s.getIntro(),
                bookCatalogService.countForShelf(s), bookCatalogService.starterList(s));
    }

    // ── Admin ──

    @Transactional(readOnly = true)
    public List<Shelf> adminList() {
        return shelfRepository.findAllByOrderBySortOrderAsc();
    }

    @Transactional
    public Shelf create(ShelfUpsertRequest req) {
        validate(req);
        String slug = req.getSlug().trim();
        if (shelfRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A shelf with slug '" + slug + "' already exists");
        }
        Instant now = Instant.now();
        Shelf s = Shelf.builder().slug(slug).createdAt(now).updatedAt(now).build();
        apply(s, req);
        Shelf saved = shelfRepository.save(s);
        auditService.record("SHELF_CREATED", "SUCCESS", "SHELF", String.valueOf(saved.getId()), "slug=" + slug);
        return saved;
    }

    @Transactional
    public Shelf update(Long id, ShelfUpsertRequest req) {
        validate(req);
        Shelf s = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found: " + id));
        String slug = req.getSlug().trim();
        if (!slug.equals(s.getSlug()) && shelfRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A shelf with slug '" + slug + "' already exists");
        }
        s.setSlug(slug);
        apply(s, req);
        s.setUpdatedAt(Instant.now());
        Shelf saved = shelfRepository.save(s);
        auditService.record("SHELF_UPDATED", "SUCCESS", "SHELF", String.valueOf(id), "slug=" + slug);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Shelf s = shelfRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelf not found: " + id));
        shelfRepository.delete(s);
        auditService.record("SHELF_DELETED", "SUCCESS", "SHELF", String.valueOf(id), "slug=" + s.getSlug());
    }

    /** Columns: slug, nameEn, nameMr, intro, sortOrder. Existing slugs are skipped. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            ShelfUpsertRequest req = ShelfUpsertRequest.builder()
                    .slug(trim(row.get("slug")))
                    .nameEn(trim(row.get("nameen")))
                    .nameMr(trim(row.get("namemr")))
                    .intro(trim(row.get("intro")))
                    .build();
            String order = trim(row.get("sortorder"));
            if (order != null) {
                try {
                    req.setSortOrder(Integer.parseInt(order));
                } catch (NumberFormatException e) {
                    result.addError(rowNum, "sortOrder must be a whole number");
                    continue;
                }
            }
            try {
                validate(req);
            } catch (ResponseStatusException e) {
                result.addError(rowNum, e.getReason());
                continue;
            }
            if (shelfRepository.existsBySlug(req.getSlug())) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            Instant now = Instant.now();
            Shelf s = Shelf.builder().slug(req.getSlug()).createdAt(now).updatedAt(now).build();
            apply(s, req);
            shelfRepository.save(s);
            result.setCreated(result.getCreated() + 1);
        }
        auditService.record("SHELF_BULK_IMPORT", "SUCCESS", "SHELF", null,
                "created=" + result.getCreated() + " skipped=" + result.getSkipped() + " failed=" + result.getFailed());
        return result;
    }

    // ── helpers ──

    private void validate(ShelfUpsertRequest req) {
        if (req.getSlug() == null || !SLUG.matcher(req.getSlug().trim()).matches() || req.getSlug().trim().length() > 60) {
            throw bad("slug must be lower-case letters, digits and hyphens (max 60)");
        }
        if (req.getNameEn() == null || req.getNameEn().trim().length() < 2 || req.getNameEn().trim().length() > 120) {
            throw bad("nameEn is required (2–120 characters)");
        }
        if (req.getNameMr() != null && req.getNameMr().trim().length() > 120) {
            throw bad("nameMr must be at most 120 characters");
        }
        if (req.getIntro() != null && req.getIntro().trim().length() > 600) {
            throw bad("intro must be at most 600 characters");
        }
        if (req.getSortOrder() != null && (req.getSortOrder() < 0 || req.getSortOrder() > 9999)) {
            throw bad("sortOrder must be between 0 and 9999");
        }
        if (req.getStarterProductIds() != null) {
            for (Long id : req.getStarterProductIds()) {
                if (id == null || !productRepository.existsById(id)) {
                    throw bad("Unknown product id in starter list: " + id);
                }
            }
        }
    }

    private void apply(Shelf s, ShelfUpsertRequest req) {
        s.setNameEn(req.getNameEn().trim());
        s.setNameMr(trim(req.getNameMr()));
        s.setIntro(trim(req.getIntro()));
        if (req.getSortOrder() != null) s.setSortOrder(req.getSortOrder());
        if (req.getActive() != null) s.setActive(req.getActive());
        if (req.getStarterProductIds() != null) {
            s.setStarterProductIds(new ArrayList<>(new LinkedHashSet<>(req.getStarterProductIds())));
        }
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

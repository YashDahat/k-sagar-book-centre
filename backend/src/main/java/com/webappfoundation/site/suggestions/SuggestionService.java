package com.webappfoundation.site.suggestions;

import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.LoyaltyEventType;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.CoinService;
import com.webappfoundation.service.LoyaltyEventService;
import com.webappfoundation.service.SpreadsheetParser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** "Suggest an idea": customer submit (rewarded via the SUGGESTION loyalty rule), public list, admin triage. */
@Service
public class SuggestionService {

    private final SuggestionRepository repository;
    private final LoyaltyEventService loyaltyEventService;
    private final CoinService coinService;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;

    public SuggestionService(SuggestionRepository repository, LoyaltyEventService loyaltyEventService,
                             CoinService coinService, SpreadsheetParser spreadsheetParser, AuditService auditService) {
        this.repository = repository;
        this.loyaltyEventService = loyaltyEventService;
        this.coinService = coinService;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public record SubmitRequest(String text, String category) {}

    public record SubmitResult(Long id, SuggestionStatus status, int coinsAwarded) {}

    public record PublicIdea(String text, String publicNote, SuggestionStatus status, SuggestionCategory category,
                             Instant createdAt) {}

    public record MyIdea(Long id, String text, SuggestionCategory category, SuggestionStatus status,
                         String publicNote, Instant createdAt) {}

    public record AdminUpdateRequest(String status, String publicNote, Boolean showPublic) {}

    // ── Customer ──

    @Transactional
    public SubmitResult submit(Integer userId, SubmitRequest req) {
        String text = req == null || req.text() == null ? null : req.text().trim();
        if (text == null || text.length() < 10 || text.length() > 1000) {
            throw bad("Please write your idea in 10–1000 characters");
        }
        SuggestionCategory category = SuggestionCategory.OTHER;
        if (req.category() != null && !req.category().isBlank()) {
            category = parse(SuggestionCategory.class, req.category());
            if (category == null) throw bad("category must be BOOKS, SERVICE, WEBSITE or OTHER");
        }
        Instant now = Instant.now();
        Suggestion s = repository.save(Suggestion.builder()
                .userId(userId).text(text).category(category).status(SuggestionStatus.NEW)
                .showPublic(false).createdAt(now).updatedAt(now).build());

        BigDecimal before = spendable(userId);
        Map<String, Object> meta = new HashMap<>();
        meta.put("suggestionId", s.getId());
        meta.put("category", category.name());
        loyaltyEventService.record(userId, LoyaltyEventType.SUGGESTION, null, meta);
        BigDecimal after = spendable(userId);
        int coins = before == null || after == null ? 0 : Math.max(0, after.subtract(before).intValue());

        auditService.record("SUGGESTION_SUBMITTED", "SUCCESS", "SUGGESTION", String.valueOf(s.getId()),
                "category=" + category + " coins=" + coins);
        return new SubmitResult(s.getId(), s.getStatus(), coins);
    }

    @Transactional(readOnly = true)
    public List<MyIdea> mine(Integer userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(s -> new MyIdea(s.getId(), s.getText(), s.getCategory(), s.getStatus(), s.getPublicNote(), s.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PublicIdea> publicList() {
        return repository.findByShowPublicTrueAndStatusInOrderByUpdatedAtDesc(
                        List.of(SuggestionStatus.PLANNED, SuggestionStatus.DONE)).stream()
                .map(s -> new PublicIdea(s.getText(), s.getPublicNote(), s.getStatus(), s.getCategory(), s.getCreatedAt()))
                .toList();
    }

    // ── Admin ──

    @Transactional(readOnly = true)
    public List<Suggestion> adminList() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Suggestion adminUpdate(Long id, AdminUpdateRequest req) {
        Suggestion s = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found: " + id));
        if (req == null) throw bad("Request body is required");
        if (req.status() != null) {
            SuggestionStatus st = parse(SuggestionStatus.class, req.status());
            if (st == null) throw bad("status must be NEW, PLANNED or DONE");
            s.setStatus(st);
        }
        if (req.publicNote() != null) {
            String note = req.publicNote().trim();
            if (note.length() > 500) throw bad("publicNote must be at most 500 characters");
            s.setPublicNote(note.isEmpty() ? null : note);
        }
        if (req.showPublic() != null) s.setShowPublic(req.showPublic());
        s.setUpdatedAt(Instant.now());
        Suggestion saved = repository.save(s);
        auditService.record("SUGGESTION_UPDATED", "SUCCESS", "SUGGESTION", String.valueOf(id),
                "status=" + saved.getStatus() + " public=" + saved.isShowPublic());
        return saved;
    }

    @Transactional
    public void adminDelete(Long id) {
        Suggestion s = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found: " + id));
        repository.delete(s);
        auditService.record("SUGGESTION_DELETED", "SUCCESS", "SUGGESTION", String.valueOf(id), null);
    }

    /** Columns: text, category, status, publicNote, showPublic. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            String text = trim(row.get("text"));
            if (text == null || text.length() < 10 || text.length() > 1000) {
                result.addError(rowNum, "text is required (10–1000 characters)");
                continue;
            }
            SuggestionCategory category = SuggestionCategory.OTHER;
            if (trim(row.get("category")) != null) {
                category = parse(SuggestionCategory.class, row.get("category"));
                if (category == null) {
                    result.addError(rowNum, "category must be BOOKS, SERVICE, WEBSITE or OTHER");
                    continue;
                }
            }
            SuggestionStatus status = SuggestionStatus.NEW;
            if (trim(row.get("status")) != null) {
                status = parse(SuggestionStatus.class, row.get("status"));
                if (status == null) {
                    result.addError(rowNum, "status must be NEW, PLANNED or DONE");
                    continue;
                }
            }
            String note = trim(row.get("publicnote"));
            if (note != null && note.length() > 500) {
                result.addError(rowNum, "publicNote must be at most 500 characters");
                continue;
            }
            String show = trim(row.get("showpublic"));
            boolean showPublic = show != null && (show.equalsIgnoreCase("true") || show.equals("1") || show.equalsIgnoreCase("yes"));
            Instant now = Instant.now();
            repository.save(Suggestion.builder().text(text).category(category).status(status).publicNote(note)
                    .showPublic(showPublic).createdAt(now).updatedAt(now).build());
            result.setCreated(result.getCreated() + 1);
        }
        auditService.record("SUGGESTION_BULK_IMPORT", "SUCCESS", "SUGGESTION", null,
                "created=" + result.getCreated() + " failed=" + result.getFailed());
        return result;
    }

    private BigDecimal spendable(Integer userId) {
        try {
            return coinService.spendable(userId);
        } catch (Exception e) {
            return null;
        }
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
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

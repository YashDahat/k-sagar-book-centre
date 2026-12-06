package com.webappfoundation.site.hunts;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webappfoundation.dto.BulkUploadResult;
import com.webappfoundation.dto.CartLineInput;
import com.webappfoundation.dto.OrderDto;
import com.webappfoundation.dto.PlaceOrderRequest;
import com.webappfoundation.dto.ProductDto;
import com.webappfoundation.dto.UpsertProductRequest;
import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.Branch;
import com.webappfoundation.model.FulfillmentType;
import com.webappfoundation.model.PaymentMode;
import com.webappfoundation.model.Product;
import com.webappfoundation.model.User;
import com.webappfoundation.model.WorkflowStage;
import com.webappfoundation.repository.BranchRepository;
import com.webappfoundation.repository.OrderRepository;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.repository.UserRepository;
import com.webappfoundation.service.AuditService;
import com.webappfoundation.service.OrderService;
import com.webappfoundation.service.ProductService;
import com.webappfoundation.service.SpreadsheetParser;
import com.webappfoundation.service.WorkflowService;
import com.webappfoundation.site.SiteConstants;
import com.webappfoundation.site.books.BookAdminService;
import com.webappfoundation.site.books.BookDetail;
import com.webappfoundation.site.books.BookDetailRepository;
import com.webappfoundation.site.books.BookDetailUpsertRequest;
import com.webappfoundation.site.books.ShelfRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Book hunts ("find it for me"). Creating one saves the request and places its ₹0 order on the {@code book-hunt}
 * workflow in one transaction (free orders land on the onPaidEntry stage, HUNTING). Staff move it on the order
 * board; cancellation goes through the foundation order cancel endpoints.
 */
@Service
public class BookHuntService {

    private static final Logger log = LoggerFactory.getLogger(BookHuntService.class);

    private final BookHuntRepository bookHuntRepository;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final WorkflowService workflowService;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final ProductService productService;
    private final ProductRepository productRepository;
    private final BookDetailRepository bookDetailRepository;
    private final BookAdminService bookAdminService;
    private final ShelfRepository shelfRepository;
    private final SpreadsheetParser spreadsheetParser;
    private final AuditService auditService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public BookHuntService(BookHuntRepository bookHuntRepository, OrderService orderService,
                           OrderRepository orderRepository, WorkflowService workflowService,
                           BranchRepository branchRepository, UserRepository userRepository,
                           ProductService productService, ProductRepository productRepository,
                           BookDetailRepository bookDetailRepository, BookAdminService bookAdminService,
                           ShelfRepository shelfRepository, SpreadsheetParser spreadsheetParser,
                           AuditService auditService) {
        this.bookHuntRepository = bookHuntRepository;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.workflowService = workflowService;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.productService = productService;
        this.productRepository = productRepository;
        this.bookDetailRepository = bookDetailRepository;
        this.bookAdminService = bookAdminService;
        this.shelfRepository = shelfRepository;
        this.spreadsheetParser = spreadsheetParser;
        this.auditService = auditService;
    }

    public record CreatedHunt(Long huntId, String huntNumber, Long orderId, String orderNumber, String stageCode,
                              String stageLabel) {}

    public record CreatedProduct(Long productId, String slug, String name) {}

    // ── Customer ──

    @Transactional
    public CreatedHunt create(Integer userId, CreateBookHuntRequest req) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in to request a book hunt");
        }
        BookHunt h = validateAndBuild(req);
        Instant now = Instant.now();
        h.setUserId(userId);
        h.setCreatedAt(now);
        h.setUpdatedAt(now);
        h = bookHuntRepository.save(h);
        h.setHuntNumber(huntNumber(h.getId()));
        h = bookHuntRepository.save(h);

        PlaceOrderRequest place = PlaceOrderRequest.builder()
                .items(List.of(CartLineInput.builder()
                        .itemType(BookHuntCatalogResolver.ITEM_TYPE).itemId(h.getId()).quantity(1).build()))
                .branchId(shopBranchId())
                .fulfillmentType(FulfillmentType.SELF_PICKUP)
                .paymentMode(PaymentMode.ONLINE)
                .build();
        OrderDto order = orderService.placeOrder(userId, place);
        h.setOrderId(order.getId());
        h.setUpdatedAt(Instant.now());
        bookHuntRepository.save(h);
        auditService.record("BOOK_HUNT_CREATED", "SUCCESS", "BOOK_HUNT", String.valueOf(h.getId()),
                "hunt=" + h.getHuntNumber() + " order=" + order.getId() + " kind=" + h.getKind());
        String stageCode = order.getCurrentStageCode();
        return new CreatedHunt(h.getId(), h.getHuntNumber(), order.getId(), order.getOrderNumber(), stageCode,
                stageLabel(order.getWorkflowCode(), stageCode));
    }

    @Transactional(readOnly = true)
    public List<BookHuntDto> myHunts(Integer userId) {
        return toDtos(bookHuntRepository.findByUserIdOrderByCreatedAtDesc(userId), false);
    }

    @Transactional(readOnly = true)
    public BookHuntDto myHunt(Integer userId, Long id) {
        BookHunt h = bookHuntRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book hunt not found: " + id));
        if (h.getUserId() == null || !h.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Book hunt not found: " + id);
        }
        return toDtos(List.of(h), false).get(0);
    }

    // ── Admin ──

    @Transactional(readOnly = true)
    public List<BookHuntDto> adminList() {
        return toDtos(bookHuntRepository.findAllByOrderByCreatedAtDesc(), true);
    }

    @Transactional(readOnly = true)
    public BookHuntDto adminGet(Long id) {
        return toDtos(List.of(require(id)), true).get(0);
    }

    @Transactional
    public BookHuntDto adminUpdate(Long id, AdminHuntUpdateRequest req) {
        BookHunt h = require(id);
        if (req == null) throw bad("Request body is required");
        if (req.getStaffNote() != null) {
            if (req.getStaffNote().length() > 4000) throw bad("staffNote must be at most 4000 characters");
            h.setStaffNote(trim(req.getStaffNote()));
        }
        if (req.getFoundItems() != null) {
            h.setFoundItemsJson(writeItems(validateItems(req.getFoundItems())));
        }
        h.setUpdatedAt(Instant.now());
        bookHuntRepository.save(h);
        auditService.record("BOOK_HUNT_UPDATED", "SUCCESS", "BOOK_HUNT", String.valueOf(id),
                "foundItems=" + readItems(h.getFoundItemsJson()).size());
        return adminGet(id);
    }

    /** Internal (seeder): set found items without audit noise. */
    @Transactional
    public void setFoundItems(Long id, List<FoundItem> items) {
        BookHunt h = require(id);
        h.setFoundItemsJson(writeItems(validateItems(items)));
        h.setUpdatedAt(Instant.now());
        bookHuntRepository.save(h);
    }

    @Transactional
    public CreatedProduct createProduct(Long huntId, CreateProductFromHuntRequest req) {
        BookHunt h = require(huntId);
        if (req == null) throw bad("Request body is required");
        String title = trim(req.getTitle());
        if (title == null || title.length() < 2 || title.length() > 200) throw bad("title is required (2–200 characters)");
        if (req.getPrice() == null || req.getPrice().signum() < 0) throw bad("a non-negative price is required");
        String shelf = trim(req.getShelf());
        if (shelf != null && !shelfRepository.existsBySlug(shelf)) throw bad("Unknown shelf: " + shelf);
        int stock = req.getStock() == null ? 1 : req.getStock();
        if (stock < 0 || stock > 9999) throw bad("stock must be between 0 and 9999");
        if (req.getDescription() != null && req.getDescription().length() > 4000) throw bad("description is too long");

        // Validate the book metadata (incl. price ≤ MRP) before creating anything.
        BookDetail detail = BookDetail.builder().build();
        bookAdminService.applyValidated(detail, BookDetailUpsertRequest.builder()
                .author(req.getAuthor()).publisher(req.getPublisher()).edition(req.getEdition())
                .editionYear(req.getEditionYear()).language(req.getLanguage()).examTags(req.getExamTags())
                .mrp(req.getMrp()).build(), req.getPrice());

        ProductDto product = productService.create(UpsertProductRequest.builder()
                .name(title)
                .description(trim(req.getDescription()))
                .price(req.getPrice())
                .category(shelf)
                .active(true)
                .workflowCode(SiteConstants.BOOK_ORDER_WORKFLOW)
                .stockTracked(true)
                .stockPerBranch(false)
                .stock(stock)
                .build());
        Instant now = Instant.now();
        detail.setProductId(product.getId());
        detail.setCreatedAt(now);
        detail.setUpdatedAt(now);
        bookDetailRepository.save(detail);

        List<FoundItem> items = new ArrayList<>(readItems(h.getFoundItemsJson()));
        items.add(FoundItem.builder().title(title).edition(trim(req.getEdition())).price(req.getPrice())
                .productId(product.getId()).productSlug(product.getSlug()).build());
        h.setFoundItemsJson(writeItems(items));
        h.setUpdatedAt(now);
        bookHuntRepository.save(h);
        auditService.record("BOOK_HUNT_PRODUCT_CREATED", "SUCCESS", "BOOK_HUNT", String.valueOf(huntId),
                "product=" + product.getId());
        return new CreatedProduct(product.getId(), product.getSlug(), product.getName());
    }

    /** Historic requests. Columns: title, author, edition, language, phone, status. No order is created. */
    @Transactional
    public BulkUploadResult bulkImport(MultipartFile file) {
        BulkUploadResult result = BulkUploadResult.builder().build();
        List<Map<String, String>> rows = spreadsheetParser.parse(file);
        int rowNum = 1;
        for (Map<String, String> row : rows) {
            rowNum++;
            String title = trim(row.get("title"));
            if (title == null || title.length() < 2 || title.length() > 200) {
                result.addError(rowNum, "title is required (2–200 characters)");
                continue;
            }
            String langRaw = trim(row.get("language"));
            HuntLanguage lang = HuntLanguage.ANY;
            if (langRaw != null) {
                lang = parseEnum(HuntLanguage.class, langRaw);
                if (lang == null) {
                    result.addError(rowNum, "language must be English, Marathi, Hindi or Any");
                    continue;
                }
            }
            String phone = null;
            String phoneRaw = trim(row.get("phone"));
            if (phoneRaw != null) {
                phone = normalizePhone(phoneRaw);
                if (phone == null) {
                    result.addError(rowNum, "phone must be a 10-digit Indian mobile number");
                    continue;
                }
            }
            String status = trim(row.get("status"));
            Instant now = Instant.now();
            BookHunt h = bookHuntRepository.save(BookHunt.builder()
                    .kind(HuntKind.SINGLE)
                    .title(title)
                    .author(limit(trim(row.get("author")), 200))
                    .edition(limit(trim(row.get("edition")), 100))
                    .language(lang)
                    .quantity(1)
                    .fulfilmentPreference(HuntFulfilment.PICKUP)
                    .phone(phone)
                    .importedStatus(status == null ? "Imported" : limit(status, 40))
                    .createdAt(now)
                    .updatedAt(now)
                    .build());
            h.setHuntNumber(huntNumber(h.getId()));
            bookHuntRepository.save(h);
            result.setCreated(result.getCreated() + 1);
        }
        auditService.record("BOOK_HUNT_BULK_IMPORT", "SUCCESS", "BOOK_HUNT", null,
                "created=" + result.getCreated() + " failed=" + result.getFailed());
        return result;
    }

    // ── Validation ──

    private BookHunt validateAndBuild(CreateBookHuntRequest req) {
        if (req == null) throw bad("Request body is required");
        HuntKind kind = parseEnum(HuntKind.class, req.getKind());
        if (kind == null) throw bad("kind must be SINGLE or LIST");
        HuntFulfilment fulfilment = parseEnum(HuntFulfilment.class, req.getFulfilmentPreference());
        if (fulfilment == null) throw bad("fulfilmentPreference must be PICKUP or DELIVERY");
        String pincode = trim(req.getPincode());
        if (fulfilment == HuntFulfilment.DELIVERY) {
            if (pincode == null || !pincode.matches("^[1-9][0-9]{5}$")) throw bad("A 6-digit pincode is required for delivery");
        } else if (pincode != null && !pincode.matches("^[1-9][0-9]{5}$")) {
            throw bad("pincode must be 6 digits");
        }
        String phone = normalizePhone(req.getPhone());
        if (phone == null) throw bad("phone must be a 10-digit Indian mobile number");
        String note = trim(req.getNote());
        if (note != null && note.length() > 500) throw bad("note must be at most 500 characters");
        String photo = trim(req.getListPhotoUrl());
        if (photo != null && (!photo.startsWith("/api/v1/media/") || photo.length() > 500)) {
            throw bad("listPhotoUrl must be an uploaded image link");
        }

        BookHunt.BookHuntBuilder b = BookHunt.builder()
                .kind(kind).fulfilmentPreference(fulfilment).pincode(pincode).phone(phone).note(note).listPhotoUrl(photo);
        if (kind == HuntKind.SINGLE) {
            String title = trim(req.getTitle());
            if (title == null || title.length() < 2 || title.length() > 200) throw bad("title is required (2–200 characters)");
            checkLen("author", req.getAuthor(), 200);
            checkLen("publisher", req.getPublisher(), 200);
            checkLen("edition", req.getEdition(), 100);
            HuntLanguage lang = HuntLanguage.ANY;
            if (req.getLanguage() != null && !req.getLanguage().isBlank()) {
                lang = parseEnum(HuntLanguage.class, req.getLanguage());
                if (lang == null) throw bad("language must be ENGLISH, MARATHI, HINDI or ANY");
            }
            int qty = req.getQuantity() == null ? 1 : req.getQuantity();
            if (qty < 1 || qty > 20) throw bad("quantity must be between 1 and 20");
            b.title(title).author(trim(req.getAuthor())).publisher(trim(req.getPublisher()))
                    .edition(trim(req.getEdition())).language(lang).quantity(qty);
        } else {
            String list = req.getListText() == null ? null : req.getListText().strip();
            if (list == null || list.isEmpty() || list.length() > 4000) throw bad("listText is required (1–4000 characters, one title per line)");
            checkLen("examOrCourse", req.getExamOrCourse(), 200);
            int copies = req.getCopies() == null ? 1 : req.getCopies();
            if (copies < 1 || copies > 200) throw bad("copies must be between 1 and 200");
            b.listText(list).examOrCourse(trim(req.getExamOrCourse())).copies(copies).language(HuntLanguage.ANY);
        }
        return b.build();
    }

    private List<FoundItem> validateItems(List<FoundItem> items) {
        List<FoundItem> out = new ArrayList<>();
        if (items == null) return out;
        if (items.size() > 100) throw bad("At most 100 found items");
        for (FoundItem i : items) {
            if (i == null) continue;
            String title = trim(i.getTitle());
            if (title == null || title.length() > 200) throw bad("Each found item needs a title (max 200 characters)");
            checkLen("edition", i.getEdition(), 100);
            if (i.getPrice() != null && i.getPrice().signum() < 0) throw bad("Found item price must not be negative");
            String slug = null;
            if (i.getProductId() != null) {
                Product p = productRepository.findById(i.getProductId())
                        .orElseThrow(() -> bad("Unknown productId " + i.getProductId()));
                slug = p.getSlug();
            }
            out.add(FoundItem.builder().title(title).edition(trim(i.getEdition())).price(i.getPrice())
                    .productId(i.getProductId()).productSlug(slug).build());
        }
        return out;
    }

    // ── Mapping ──

    private List<BookHuntDto> toDtos(List<BookHunt> hunts, boolean admin) {
        List<Long> orderIds = hunts.stream().map(BookHunt::getOrderId).filter(Objects::nonNull).toList();
        Map<Long, com.webappfoundation.model.Order> orders = orderIds.isEmpty() ? Map.of()
                : orderRepository.findAllById(orderIds).stream()
                .collect(Collectors.toMap(com.webappfoundation.model.Order::getId, Function.identity(), (a, b) -> a));
        Map<String, Map<String, WorkflowStage>> stageCache = new HashMap<>();
        Map<Integer, String> names = new HashMap<>();
        List<BookHuntDto> out = new ArrayList<>();
        for (BookHunt h : hunts) {
            com.webappfoundation.model.Order o = h.getOrderId() == null ? null : orders.get(h.getOrderId());
            WorkflowStage stage = null;
            if (o != null && o.getCurrentStageCode() != null) {
                Map<String, WorkflowStage> stages = stageCache.computeIfAbsent(o.getWorkflowCode(),
                        code -> workflowService.stages(code).stream()
                                .collect(Collectors.toMap(WorkflowStage::getCode, Function.identity(), (a, b) -> a)));
                stage = stages.get(o.getCurrentStageCode());
            }
            BookHuntDto.BookHuntDtoBuilder b = BookHuntDto.builder()
                    .id(h.getId()).huntNumber(h.getHuntNumber()).kind(h.getKind())
                    .title(h.getTitle()).author(h.getAuthor()).publisher(h.getPublisher()).edition(h.getEdition())
                    .language(h.getLanguage()).quantity(h.getQuantity()).listText(h.getListText())
                    .listPreview(preview(h)).examOrCourse(h.getExamOrCourse()).copies(h.getCopies())
                    .fulfilmentPreference(h.getFulfilmentPreference()).pincode(h.getPincode()).phone(h.getPhone())
                    .note(h.getNote()).listPhotoUrl(h.getListPhotoUrl())
                    .foundItems(readItems(h.getFoundItemsJson()))
                    .orderId(h.getOrderId())
                    .orderNumber(o == null ? null : o.getOrderNumber())
                    .stageCode(o == null ? null : o.getCurrentStageCode())
                    .stageLabel(stage != null ? stage.getLabel() : (o == null ? h.getImportedStatus() : o.getCurrentStageCode()))
                    .cancellable(stage != null && stage.isCancellable())
                    .terminal(stage != null && stage.isTerminal())
                    .cancelReason(o == null ? null : o.getCancelReason())
                    .createdAt(h.getCreatedAt()).updatedAt(h.getUpdatedAt());
            if (admin) {
                b.userId(h.getUserId()).staffNote(h.getStaffNote()).importedStatus(h.getImportedStatus())
                        .customerName(h.getUserId() == null ? null : names.computeIfAbsent(h.getUserId(), this::customerName));
            }
            out.add(b.build());
        }
        return out;
    }

    private String customerName(Integer userId) {
        return userRepository.findById(userId)
                .map(u -> ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                        + (u.getLastName() == null ? "" : u.getLastName())).trim())
                .orElse(null);
    }

    private String stageLabel(String workflowCode, String stageCode) {
        if (workflowCode == null || stageCode == null) return stageCode;
        return workflowService.stages(workflowCode).stream()
                .filter(s -> s.getCode().equals(stageCode)).map(WorkflowStage::getLabel).findFirst().orElse(stageCode);
    }

    private static String preview(BookHunt h) {
        if (h.getKind() == HuntKind.LIST && h.getListText() != null) {
            String[] lines = h.getListText().split("\\R");
            String first = lines.length == 0 ? "" : lines[0].trim();
            int more = 0;
            for (int i = 1; i < lines.length; i++) if (!lines[i].isBlank()) more++;
            String base = h.getExamOrCourse() != null ? h.getExamOrCourse() + ": " + first : first;
            return more > 0 ? base + " (+" + more + " more)" : base;
        }
        return h.getTitle();
    }

    private Long shopBranchId() {
        return branchRepository.findBySlug(SiteConstants.SHOP_BRANCH_SLUG)
                .filter(Branch::isActive).map(Branch::getId).orElse(null);
    }

    private BookHunt require(Long id) {
        return bookHuntRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book hunt not found: " + id));
    }

    private List<FoundItem> readItems(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<List<FoundItem>>() {});
        } catch (Exception e) {
            log.warn("Unreadable foundItems JSON: {}", e.getMessage());
            return List.of();
        }
    }

    private String writeItems(List<FoundItem> items) {
        try {
            return objectMapper.writeValueAsString(items == null ? List.of() : items);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save found items");
        }
    }

    static String normalizePhone(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("[\\s()-]", "");
        if (digits.startsWith("+91")) digits = digits.substring(3);
        else if (digits.length() == 12 && digits.startsWith("91")) digits = digits.substring(2);
        else if (digits.length() == 11 && digits.startsWith("0")) digits = digits.substring(1);
        return digits.matches("^[6-9][0-9]{9}$") ? digits : null;
    }

    private static String huntNumber(Long id) {
        return "HUNT-" + (24000 + id);
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void checkLen(String field, String v, int max) {
        if (v != null && v.trim().length() > max) throw bad(field + " must be at most " + max + " characters");
    }

    private static String limit(String v, int max) {
        return v == null || v.length() <= max ? v : v.substring(0, max);
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }

    private static String trim(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }

    @SuppressWarnings("unused")
    private static boolean isUser(User u) {
        return u != null;
    }

    @SuppressWarnings("unused")
    private static BigDecimal zero() {
        return BigDecimal.ZERO;
    }
}

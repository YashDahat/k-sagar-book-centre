package com.webappfoundation.site.seed;

import com.webappfoundation.dto.UpsertBranchRequest;
import com.webappfoundation.dto.UpsertProductRequest;
import com.webappfoundation.model.Branch;
import com.webappfoundation.model.Product;
import com.webappfoundation.model.User;
import com.webappfoundation.repository.BranchRepository;
import com.webappfoundation.repository.ProductRepository;
import com.webappfoundation.repository.UserRepository;
import com.webappfoundation.service.BranchService;
import com.webappfoundation.service.OrderService;
import com.webappfoundation.service.ProductService;
import com.webappfoundation.site.SiteConstants;
import com.webappfoundation.site.books.BookDetail;
import com.webappfoundation.site.books.BookDetailRepository;
import com.webappfoundation.site.books.BookLanguage;
import com.webappfoundation.site.books.ExamTag;
import com.webappfoundation.site.books.Shelf;
import com.webappfoundation.site.books.ShelfRepository;
import com.webappfoundation.site.hunts.BookHuntRepository;
import com.webappfoundation.site.hunts.BookHuntService;
import com.webappfoundation.site.hunts.CreateBookHuntRequest;
import com.webappfoundation.site.hunts.FoundItem;
import com.webappfoundation.site.suggestions.Suggestion;
import com.webappfoundation.site.suggestions.SuggestionCategory;
import com.webappfoundation.site.suggestions.SuggestionRepository;
import com.webappfoundation.site.suggestions.SuggestionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Seeds K'sagar Book Centre's branch, exam shelves, demo catalogue (Product + BookDetail), demo suggestions
 * and three demo book hunts. Idempotent per section; never fails boot.
 *
 * <p>ALL PRICES ARE DEMO VALUES. Replace with the shop's real catalogue and prices.
 */
@Component
@Order(20)
public class BookStoreSeeder {

    private static final Logger log = LoggerFactory.getLogger(BookStoreSeeder.class);
    private static final String DEMO_NOTE = "Demo price — replace with the shop's price";

    private final BranchRepository branchRepository;
    private final BranchService branchService;
    private final ShelfRepository shelfRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final BookDetailRepository bookDetailRepository;
    private final SuggestionRepository suggestionRepository;
    private final BookHuntRepository bookHuntRepository;
    private final BookHuntService bookHuntService;
    private final OrderService orderService;
    private final UserRepository userRepository;

    @Value("${admin.email:owner@yourbusiness.com}")
    private String adminEmail;

    public BookStoreSeeder(BranchRepository branchRepository, BranchService branchService,
                           ShelfRepository shelfRepository, ProductRepository productRepository,
                           ProductService productService, BookDetailRepository bookDetailRepository,
                           SuggestionRepository suggestionRepository, BookHuntRepository bookHuntRepository,
                           BookHuntService bookHuntService, OrderService orderService,
                           UserRepository userRepository) {
        this.branchRepository = branchRepository;
        this.branchService = branchService;
        this.shelfRepository = shelfRepository;
        this.productRepository = productRepository;
        this.productService = productService;
        this.bookDetailRepository = bookDetailRepository;
        this.suggestionRepository = suggestionRepository;
        this.bookHuntRepository = bookHuntRepository;
        this.bookHuntService = bookHuntService;
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    private record BookSpec(String slug, String name, String author, String publisher, String edition,
                            BookLanguage language, Set<ExamTag> tags, String price, String mrp, String category,
                            int stock, boolean latest, boolean rare) {}

    private record ShelfSpec(String slug, String nameEn, String nameMr, String intro, int sortOrder,
                             List<String> starterSlugs) {}

    // Replace with the shop's real catalogue. Prices are demo values only.
    private static final List<BookSpec> BOOKS = List.of(
            new BookSpec("ancient-india-prachin-bharat", "Ancient India – Prachin Bharat", null, "K'Sagar", "20th edition",
                    BookLanguage.MARATHI, Set.of(ExamTag.MPSC, ExamTag.UPSC), "360", "360", "mpsc", 15, true, false),
            new BookSpec("indian-polity-bharatiya-rajyaghatana", "Indian Polity – Bharatiya Rajyaghatana", null, "K'Sagar", "6th revised edition",
                    BookLanguage.MARATHI, Set.of(ExamTag.MPSC), "450", "450", "mpsc", 12, true, false),
            new BookSpec("samanya-vidnyan-general-science-marathi", "Samanya Vidnyan (Lucent's General Science, Marathi)", null, "Lucent", null,
                    BookLanguage.MARATHI, Set.of(ExamTag.MPSC), "255", "270", "mpsc", 18, false, false),
            new BookSpec("modern-india-bipin-chandra-marathi", "Modern India (Marathi)", "Bipin Chandra", null, null,
                    BookLanguage.MARATHI, Set.of(ExamTag.UPSC, ExamTag.MPSC), "320", "340", "upsc", 10, false, false),
            new BookSpec("savadi-maharashtracha-pragat-atlas", "Savadi's Maharashtracha Pragat Atlas", null, "Savadi", null,
                    BookLanguage.MARATHI, Set.of(ExamTag.MPSC), "295", "310", "mpsc", 8, false, false),
            new BookSpec("mpsc-psi-sti-aso-purvapariksha-margadarshak", "MPSC PSI-STI-ASO Purvapariksha Margadarshak", null, null, null,
                    BookLanguage.MARATHI, Set.of(ExamTag.MPSC), "480", "495", "mpsc", 14, false, false),
            new BookSpec("indian-polity-m-laxmikanth", "Indian Polity", "M. Laxmikanth", null, "7th edition",
                    BookLanguage.ENGLISH, Set.of(ExamTag.UPSC), "825", "860", "upsc", 20, true, false),
            new BookSpec("quantitative-aptitude-rs-aggarwal", "Quantitative Aptitude", "R.S. Aggarwal", null, null,
                    BookLanguage.ENGLISH, Set.of(ExamTag.BANKING_SSC), "690", "725", "banking-ssc", 16, false, false),
            new BookSpec("truemans-ugc-net-set-general-paper-1", "Trueman's UGC NET/SET General Paper I", null, "Trueman", null,
                    BookLanguage.ENGLISH, Set.of(ExamTag.NET_SET), "540", "560", "net-set", 9, false, false),
            new BookSpec("grays-anatomy-for-students", "Gray's Anatomy for Students", null, null, "5th edition",
                    BookLanguage.ENGLISH, Set.of(ExamTag.MEDICAL), "3950", "4150", "medical", 6, true, false),
            new BookSpec("harrisons-principles-of-internal-medicine", "Harrison's Principles of Internal Medicine (2 volumes)", null, null, "21st edition",
                    BookLanguage.ENGLISH, Set.of(ExamTag.MEDICAL), "11500", "12000", "medical", 5, true, false),
            new BookSpec("shriman-yogi-ranjit-desai", "Shriman Yogi", "Ranjit Desai", null, null,
                    BookLanguage.MARATHI, Set.of(ExamTag.LITERATURE), "680", "700", "literature", 11, false, false),
            new BookSpec("mrutyunjay-shivaji-sawant", "Mrutyunjay", "Shivaji Sawant", null, null,
                    BookLanguage.MARATHI, Set.of(ExamTag.LITERATURE), "520", "550", "literature", 13, false, false),
            new BookSpec("yugandhar-shivaji-sawant", "Yugandhar", "Shivaji Sawant", null, null,
                    BookLanguage.MARATHI, Set.of(ExamTag.LITERATURE, ExamTag.RARE), "650", "690", "rare", 5, false, true));

    private static final List<ShelfSpec> SHELVES = List.of(
            new ShelfSpec("mpsc", "MPSC", "एमपीएससी",
                    "Rajyaseva, PSI-STI-ASO and other MPSC exams: the Marathi and English titles aspirants ask us for most.", 10,
                    List.of("ancient-india-prachin-bharat", "indian-polity-bharatiya-rajyaghatana", "samanya-vidnyan-general-science-marathi",
                            "savadi-maharashtracha-pragat-atlas", "mpsc-psi-sti-aso-purvapariksha-margadarshak", "modern-india-bipin-chandra-marathi")),
            new ShelfSpec("upsc", "UPSC", "यूपीएससी",
                    "Civil Services prelims and mains: standard references in English and Marathi.", 20,
                    List.of("indian-polity-m-laxmikanth", "modern-india-bipin-chandra-marathi", "ancient-india-prachin-bharat")),
            new ShelfSpec("banking-ssc", "Banking & SSC", "बँकिंग व एसएससी",
                    "Aptitude, reasoning and English for bank and SSC exams.", 30,
                    List.of("quantitative-aptitude-rs-aggarwal")),
            new ShelfSpec("net-set", "NET / SET", "नेट / सेट",
                    "UGC NET and SET: general paper and subject guides.", 40,
                    List.of("truemans-ugc-net-set-general-paper-1")),
            new ShelfSpec("medical", "Medical", "वैद्यकीय",
                    "Textbooks for medical students and doctors. Ask us for the latest edition.", 50,
                    List.of("grays-anatomy-for-students", "harrisons-principles-of-internal-medicine")),
            new ShelfSpec("literature", "Marathi literature & novels", "साहित्य",
                    "Classic Marathi novels readers keep coming back for.", 60,
                    List.of("shriman-yogi-ranjit-desai", "mrutyunjay-shivaji-sawant", "yugandhar-shivaji-sawant")),
            new ShelfSpec("rare", "Rare books", "दुर्मिळ",
                    "Hard-to-find and older editions. If it isn't here, ask us to hunt it down.", 70,
                    List.of("yugandhar-shivaji-sawant")));

    @EventListener(ApplicationReadyEvent.class)
    @Order(20)
    public void seed() {
        safely("branch", this::seedBranch);
        safely("catalogue", this::seedBooks);
        safely("shelves", this::seedShelves);
        safely("suggestions", this::seedSuggestions);
        safely("book hunts", this::seedHunts);
    }

    private void safely(String what, Runnable r) {
        try {
            r.run();
        } catch (Exception e) {
            log.warn("[seed] {} seeding skipped: {}", what, e.getMessage());
        }
    }

    // ── Branch ──

    private void seedBranch() {
        if (branchRepository.findBySlug(SiteConstants.SHOP_BRANCH_SLUG).isPresent()) {
            return;
        }
        UpsertBranchRequest req = UpsertBranchRequest.builder()
                .name("K'sagar Book Centre, Appa Balwant Chowk")
                .slug(SiteConstants.SHOP_BRANCH_SLUG)
                .phone("+919823121395")
                .addressLine("639, Nuten Classic Building, NC Kelkar Road, Appa Balwant Chowk, Narayan Peth")
                .city("Pune")
                .state("Maharashtra")
                .pincode("411030")
                .latitude(18.516281)
                .longitude(73.852808)
                .googleMapsUrl("https://www.google.com/maps/search/?api=1&query=18.516281,73.852808")
                .openingHours("Daily 10 AM – 9 PM")
                .active(true)
                .build();
        List<Branch> all = branchRepository.findAll();
        if (all.size() == 1) {
            branchService.update(all.get(0).getId(), req);
        } else {
            branchService.create(req);
        }
        log.info("[seed] shop branch ready");
    }

    // ── Catalogue ──

    private void seedBooks() {
        int created = 0;
        for (BookSpec b : BOOKS) {
            Optional<Product> existing = productRepository.findBySlug(b.slug());
            Long productId;
            if (existing.isPresent()) {
                productId = existing.get().getId();
            } else {
                if (productRepository.existsByNameIgnoreCase(b.name())) {
                    continue;
                }
                List<String> features = new ArrayList<>();
                if (b.edition() != null) features.add(b.edition());
                features.add("Printed MRP ₹" + b.mrp());
                features.add(DEMO_NOTE);
                productId = productService.create(UpsertProductRequest.builder()
                        .name(b.name())
                        .slug(b.slug())
                        .description(description(b))
                        .price(new BigDecimal(b.price()))
                        .category(b.category())
                        .active(true)
                        .workflowCode(SiteConstants.BOOK_ORDER_WORKFLOW)
                        .stockTracked(true)
                        .stockPerBranch(false)
                        .stock(b.stock())
                        .features(features)
                        .build()).getId();
                created++;
            }
            if (!bookDetailRepository.existsByProductId(productId)) {
                Instant now = Instant.now();
                bookDetailRepository.save(BookDetail.builder()
                        .productId(productId)
                        .author(b.author())
                        .publisher(b.publisher())
                        .edition(b.edition())
                        .language(b.language())
                        .examTags(new LinkedHashSet<>(b.tags()))
                        .mrp(new BigDecimal(b.mrp()))
                        .latestEdition(b.latest())
                        .rare(b.rare())
                        .createdAt(now)
                        .updatedAt(now)
                        .build());
            }
        }
        if (created > 0) {
            log.info("[seed] created {} demo books (demo prices — replace with the shop's real catalogue)", created);
        }
    }

    private static String description(BookSpec b) {
        StringBuilder sb = new StringBuilder(b.name());
        if (b.author() != null) sb.append(" by ").append(b.author());
        sb.append(". ");
        if (b.edition() != null) sb.append(b.edition()).append(", ");
        sb.append(b.language().name().charAt(0)).append(b.language().name().substring(1).toLowerCase()).append(".");
        sb.append(" Ask at the counter if you need a different edition — we'll find it.");
        return sb.toString();
    }

    // ── Shelves ──

    private void seedShelves() {
        Instant now = Instant.now();
        for (ShelfSpec s : SHELVES) {
            if (shelfRepository.existsBySlug(s.slug())) continue;
            List<Long> starter = new ArrayList<>();
            for (String slug : s.starterSlugs()) {
                productRepository.findBySlug(slug).ifPresent(p -> starter.add(p.getId()));
            }
            shelfRepository.save(Shelf.builder()
                    .slug(s.slug()).nameEn(s.nameEn()).nameMr(s.nameMr()).intro(s.intro())
                    .sortOrder(s.sortOrder()).active(true).starterProductIds(starter)
                    .createdAt(now).updatedAt(now).build());
        }
    }

    // ── Suggestions ──

    private void seedSuggestions() {
        if (suggestionRepository.count() > 0) return;
        Instant now = Instant.now();
        suggestionRepository.save(Suggestion.builder()
                .text("Keep a stock list for NET-SET Paper II Marathi").category(SuggestionCategory.BOOKS)
                .status(SuggestionStatus.PLANNED).showPublic(true).createdAt(now).updatedAt(now).build());
        suggestionRepository.save(Suggestion.builder()
                .text("Show printed MRP online").category(SuggestionCategory.WEBSITE)
                .status(SuggestionStatus.DONE).publicNote("Now on every book page").showPublic(true)
                .createdAt(now).updatedAt(now).build());
        suggestionRepository.save(Suggestion.builder()
                .text("Send a WhatsApp message when a book hunt finds my title").category(SuggestionCategory.SERVICE)
                .status(SuggestionStatus.NEW).showPublic(false).createdAt(now).updatedAt(now).build());
    }

    // ── Demo book hunts (for the seeded owner account, the only account the foundation seeds) ──

    private void seedHunts() {
        if (bookHuntRepository.count() > 0) return;
        Optional<User> demo = userRepository.findByEmail(adminEmail);
        if (demo.isEmpty()) return;
        Integer uid = demo.get().getId();

        bookHuntService.create(uid, CreateBookHuntRequest.builder()
                .kind("SINGLE")
                .title("Park's Textbook of Preventive and Social Medicine")
                .edition("Latest edition")
                .language("ENGLISH")
                .quantity(1)
                .fulfilmentPreference("PICKUP")
                .phone("9876543210")
                .note("Needed for PSM term exams.")
                .build());

        BookHuntService.CreatedHunt list = bookHuntService.create(uid, CreateBookHuntRequest.builder()
                .kind("LIST")
                .examOrCourse("MPSC Rajyaseva prelims")
                .listText("Ancient India – Prachin Bharat\nIndian Polity – Bharatiya Rajyaghatana\n"
                        + "Maharashtracha Pragat Atlas\nRajyaseva previous year question papers (Marathi)\n"
                        + "Maharashtra economy notes (Marathi)")
                .copies(1)
                .fulfilmentPreference("PICKUP")
                .phone("9876543210")
                .build());
        orderService.advanceStage(list.orderId(), "FOUND");
        List<FoundItem> found = new ArrayList<>();
        addFound(found, "ancient-india-prachin-bharat");
        addFound(found, "indian-polity-bharatiya-rajyaghatana");
        addFound(found, "savadi-maharashtracha-pragat-atlas");
        bookHuntService.setFoundItems(list.huntId(), found);

        BookHuntService.CreatedHunt closed = bookHuntService.create(uid, CreateBookHuntRequest.builder()
                .kind("SINGLE")
                .title("Old Marathi edition of Shyamchi Aai, hardbound")
                .language("MARATHI")
                .quantity(1)
                .fulfilmentPreference("PICKUP")
                .phone("9876543210")
                .build());
        orderService.advanceStage(closed.orderId(), "FOUND");
        orderService.advanceStage(closed.orderId(), "CLOSED");
        log.info("[seed] created 3 demo book hunts");
    }

    private void addFound(List<FoundItem> found, String slug) {
        productRepository.findBySlug(slug).ifPresent(p -> {
            String edition = bookDetailRepository.findByProductId(p.getId()).map(BookDetail::getEdition).orElse(null);
            found.add(FoundItem.builder().title(p.getName()).edition(edition).price(p.getPrice()).productId(p.getId()).build());
        });
    }
}

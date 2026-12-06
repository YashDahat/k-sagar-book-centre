package com.webappfoundation.site.books;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public, read-only shelves and book catalogue. */
@RestController
@RequestMapping("/api/v1")
public class BookPublicController {

    private final ShelfService shelfService;
    private final BookCatalogService bookCatalogService;

    public BookPublicController(ShelfService shelfService, BookCatalogService bookCatalogService) {
        this.shelfService = shelfService;
        this.bookCatalogService = bookCatalogService;
    }

    @GetMapping("/shelves")
    public List<ShelfService.ShelfSummary> shelves() {
        return shelfService.publicList();
    }

    @GetMapping("/shelves/{slug}")
    public ShelfService.ShelfPage shelf(@PathVariable String slug) {
        return shelfService.publicGet(slug);
    }

    @GetMapping("/books")
    public PageResult<BookCardDto> books(@RequestParam(required = false) String shelf,
                                         @RequestParam(required = false) String q,
                                         @RequestParam(required = false) String language,
                                         @RequestParam(required = false) String exam,
                                         @RequestParam(required = false) String author,
                                         @RequestParam(required = false) String publisher,
                                         @RequestParam(required = false) Boolean latestOnly,
                                         @RequestParam(required = false) Boolean inStock,
                                         @RequestParam(required = false) String sort,
                                         @RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size) {
        return bookCatalogService.search(shelf, q, language, exam, author, publisher, latestOnly, inStock, sort, page, size);
    }

    @GetMapping("/books/facets")
    public BookCatalogService.Facets facets() {
        return bookCatalogService.facets();
    }

    @GetMapping("/books/{slug}")
    public BookPageDto book(@PathVariable String slug) {
        return bookCatalogService.getBySlug(slug);
    }
}

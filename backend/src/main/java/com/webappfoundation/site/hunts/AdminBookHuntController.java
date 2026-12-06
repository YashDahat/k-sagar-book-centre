package com.webappfoundation.site.hunts;

import com.webappfoundation.dto.BulkUploadResult;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin book hunts. Stage moves happen on the foundation order board (workflow book-hunt). */
@RestController
@RequestMapping("/api/v1/admin/book-hunts")
public class AdminBookHuntController {

    private final BookHuntService bookHuntService;

    public AdminBookHuntController(BookHuntService bookHuntService) {
        this.bookHuntService = bookHuntService;
    }

    @GetMapping
    public List<BookHuntDto> list() {
        return bookHuntService.adminList();
    }

    @GetMapping("/{id}")
    public BookHuntDto get(@PathVariable Long id) {
        return bookHuntService.adminGet(id);
    }

    @PutMapping("/{id}")
    public BookHuntDto update(@PathVariable Long id, @RequestBody AdminHuntUpdateRequest req) {
        return bookHuntService.adminUpdate(id, req);
    }

    @PostMapping("/{id}/create-product")
    public BookHuntService.CreatedProduct createProduct(@PathVariable Long id, @RequestBody CreateProductFromHuntRequest req) {
        return bookHuntService.createProduct(id, req);
    }

    @PostMapping(value = "/bulk-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return bookHuntService.bulkImport(file);
    }
}

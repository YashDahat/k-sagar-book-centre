package com.webappfoundation.site.books;

import com.webappfoundation.dto.BulkUploadResult;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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

/** Admin book metadata (BookDetail per Product). Products themselves are managed at /admin/products. */
@RestController
@RequestMapping("/api/v1/admin/books")
public class AdminBookController {

    private final BookAdminService bookAdminService;

    public AdminBookController(BookAdminService bookAdminService) {
        this.bookAdminService = bookAdminService;
    }

    @GetMapping
    public List<BookAdminService.AdminBookRow> list() {
        return bookAdminService.list();
    }

    @PutMapping("/{productId}")
    public BookAdminService.AdminBookRow upsert(@PathVariable Long productId, @RequestBody BookDetailUpsertRequest req) {
        return bookAdminService.upsert(productId, req);
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> delete(@PathVariable Long productId) {
        bookAdminService.delete(productId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/bulk-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return bookAdminService.bulkImport(file);
    }
}

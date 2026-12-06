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

/** Admin shelves (ADMIN via the /api/v1/admin/** rule). */
@RestController
@RequestMapping("/api/v1/admin/shelves")
public class AdminShelfController {

    private final ShelfService shelfService;

    public AdminShelfController(ShelfService shelfService) {
        this.shelfService = shelfService;
    }

    @GetMapping
    public List<Shelf> list() {
        return shelfService.adminList();
    }

    @PostMapping
    public Shelf create(@RequestBody ShelfUpsertRequest req) {
        return shelfService.create(req);
    }

    @PutMapping("/{id}")
    public Shelf update(@PathVariable Long id, @RequestBody ShelfUpsertRequest req) {
        return shelfService.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        shelfService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/bulk-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return shelfService.bulkImport(file);
    }
}

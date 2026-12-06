package com.webappfoundation.site.suggestions;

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

/** Admin triage of suggestions. */
@RestController
@RequestMapping("/api/v1/admin/suggestions")
public class AdminSuggestionController {

    private final SuggestionService suggestionService;

    public AdminSuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping
    public List<Suggestion> list() {
        return suggestionService.adminList();
    }

    @PutMapping("/{id}")
    public Suggestion update(@PathVariable Long id, @RequestBody SuggestionService.AdminUpdateRequest req) {
        return suggestionService.adminUpdate(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        suggestionService.adminDelete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/bulk-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResult bulkUpload(@RequestParam("file") MultipartFile file) {
        return suggestionService.bulkImport(file);
    }
}

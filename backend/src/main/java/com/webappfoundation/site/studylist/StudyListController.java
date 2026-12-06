package com.webappfoundation.site.studylist;

import com.webappfoundation.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Signed-in study list (favourites). */
@RestController
@RequestMapping("/api/v1/study-list")
public class StudyListController {

    private final StudyListService studyListService;

    public StudyListController(StudyListService studyListService) {
        this.studyListService = studyListService;
    }

    public record AddRequest(Long productId) {}

    public record OwnedRequest(Boolean owned) {}

    @GetMapping
    public List<StudyListService.StudyListEntry> list(@CurrentUser Integer userId) {
        return studyListService.list(requireUser(userId));
    }

    @GetMapping("/ids")
    public List<Long> ids(@CurrentUser Integer userId) {
        return studyListService.productIds(requireUser(userId));
    }

    @PostMapping
    public StudyListService.StudyListEntry add(@CurrentUser Integer userId, @RequestBody AddRequest req) {
        return studyListService.add(requireUser(userId), req == null ? null : req.productId());
    }

    @PatchMapping("/{productId}")
    public StudyListService.StudyListEntry owned(@CurrentUser Integer userId, @PathVariable Long productId,
                                                 @RequestBody OwnedRequest req) {
        return studyListService.setOwned(requireUser(userId), productId, req == null ? null : req.owned());
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> remove(@CurrentUser Integer userId, @PathVariable Long productId) {
        studyListService.remove(requireUser(userId), productId);
        return ResponseEntity.noContent().build();
    }

    private static Integer requireUser(Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return userId;
    }
}

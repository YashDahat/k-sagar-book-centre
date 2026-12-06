package com.webappfoundation.site.suggestions;

import com.webappfoundation.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** "Suggest an idea": submit + my ideas (signed-in), and the public "ideas we acted on" list. */
@RestController
@RequestMapping("/api/v1/suggestions")
public class SuggestionController {

    private final SuggestionService suggestionService;

    public SuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SuggestionService.SubmitResult submit(@CurrentUser Integer userId,
                                                 @RequestBody SuggestionService.SubmitRequest req) {
        return suggestionService.submit(requireUser(userId), req);
    }

    @GetMapping("/mine")
    public List<SuggestionService.MyIdea> mine(@CurrentUser Integer userId) {
        return suggestionService.mine(requireUser(userId));
    }

    @GetMapping("/public")
    public List<SuggestionService.PublicIdea> publicList() {
        return suggestionService.publicList();
    }

    private static Integer requireUser(Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return userId;
    }
}

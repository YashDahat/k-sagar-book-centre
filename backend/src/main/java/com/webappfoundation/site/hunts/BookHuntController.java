package com.webappfoundation.site.hunts;

import com.webappfoundation.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Customer book hunts (signed-in only). Cancel via the foundation POST /api/v1/orders/{orderId}/cancel. */
@RestController
@RequestMapping("/api/v1/book-hunts")
public class BookHuntController {

    private final BookHuntService bookHuntService;

    public BookHuntController(BookHuntService bookHuntService) {
        this.bookHuntService = bookHuntService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookHuntService.CreatedHunt create(@CurrentUser Integer userId, @RequestBody CreateBookHuntRequest req) {
        return bookHuntService.create(requireUser(userId), req);
    }

    @GetMapping
    public List<BookHuntDto> mine(@CurrentUser Integer userId) {
        return bookHuntService.myHunts(requireUser(userId));
    }

    @GetMapping("/{id}")
    public BookHuntDto one(@CurrentUser Integer userId, @PathVariable Long id) {
        return bookHuntService.myHunt(requireUser(userId), id);
    }

    private static Integer requireUser(Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return userId;
    }
}

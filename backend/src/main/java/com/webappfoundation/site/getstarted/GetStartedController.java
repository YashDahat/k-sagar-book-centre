package com.webappfoundation.site.getstarted;

import com.webappfoundation.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Signed-in "Get started" checklist. */
@RestController
public class GetStartedController {

    private final GetStartedService getStartedService;

    public GetStartedController(GetStartedService getStartedService) {
        this.getStartedService = getStartedService;
    }

    @GetMapping("/api/v1/me/get-started")
    public GetStartedService.GetStarted getStarted(@CurrentUser Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return getStartedService.forUser(userId);
    }
}

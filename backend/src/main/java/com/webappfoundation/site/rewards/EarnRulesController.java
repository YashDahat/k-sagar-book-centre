package com.webappfoundation.site.rewards;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public read-only "ways to earn coins". Lives under /api/v1/rewards because the foundation's
 * SecurityConfig makes every /api/v1/loyalty/** path require sign-in.
 */
@RestController
public class EarnRulesController {

    private final EarnRulesService earnRulesService;

    public EarnRulesController(EarnRulesService earnRulesService) {
        this.earnRulesService = earnRulesService;
    }

    @GetMapping("/api/v1/rewards/earn-rules")
    public List<EarnRulesService.EarnRule> earnRules() {
        return earnRulesService.earnRules();
    }
}

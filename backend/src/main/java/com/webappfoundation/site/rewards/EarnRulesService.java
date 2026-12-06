package com.webappfoundation.site.rewards;

import com.webappfoundation.dto.LoyaltyEventRuleDto;
import com.webappfoundation.model.LoyaltyEventType;
import com.webappfoundation.service.LoyaltyConfigService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Public "ways to earn" read model generated from the live loyalty rules (never hard-coded numbers):
 * every rule with earnsCoins=true and points &gt; 0, except PURCHASE (purchase coins follow the tier rate).
 */
@Service
public class EarnRulesService {

    private final LoyaltyConfigService loyaltyConfigService;

    public EarnRulesService(LoyaltyConfigService loyaltyConfigService) {
        this.loyaltyConfigService = loyaltyConfigService;
    }

    public record EarnRule(LoyaltyEventType eventType, String label, int coins, String limitNote) {}

    public List<EarnRule> earnRules() {
        return loyaltyConfigService.listEventRules().stream()
                .filter(LoyaltyEventRuleDto::isEarnsCoins)
                .filter(r -> r.getEventType() != LoyaltyEventType.PURCHASE)
                .filter(r -> r.getPoints() != null && r.getPoints().compareTo(BigDecimal.ZERO) > 0)
                .map(r -> new EarnRule(r.getEventType(), label(r.getEventType()), r.getPoints().intValue(), limitNote(r)))
                .toList();
    }

    private static String label(LoyaltyEventType t) {
        return switch (t) {
            case REVIEW -> "Rate and review a book";
            case REVIEW_MEDIA -> "Add a photo to your review";
            case FEEDBACK -> "Tell us how your order or book hunt went";
            case SUGGESTION -> "Suggest an idea for the shop";
            case REFERRAL_PURCHASE -> "Refer a friend who places an order";
            case REFERRAL_SIGNUP -> "Refer a friend who joins";
            case SIGNUP -> "Create your account";
            case PROFILE_COMPLETE -> "Complete your profile";
            case NOTIF_OPT_IN -> "Turn on order updates";
            case SHARE_CLICK -> "Share a book with a friend";
            default -> {
                String n = t.name().replace('_', ' ').toLowerCase(Locale.ROOT);
                yield Character.toUpperCase(n.charAt(0)) + n.substring(1);
            }
        };
    }

    private static String limitNote(LoyaltyEventRuleDto r) {
        if (r.getEventType() == LoyaltyEventType.FEEDBACK) return "Once per order";
        if (r.isOnceOnly()) return "Once per account";
        if (r.getPerDayCap() != null) return "Up to " + r.getPerDayCap() + " per day";
        if (r.getEventType() == LoyaltyEventType.REVIEW || r.getEventType() == LoyaltyEventType.REVIEW_MEDIA) {
            return "For submitting a review, whatever your rating";
        }
        return null;
    }
}

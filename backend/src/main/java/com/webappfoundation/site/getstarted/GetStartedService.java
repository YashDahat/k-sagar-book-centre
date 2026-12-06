package com.webappfoundation.site.getstarted;

import com.webappfoundation.model.PaymentState;
import com.webappfoundation.repository.OrderRepository;
import com.webappfoundation.repository.UserAddressRepository;
import com.webappfoundation.site.SiteConstants;
import com.webappfoundation.site.hunts.BookHuntRepository;
import com.webappfoundation.site.studylist.StudyListItemRepository;
import com.webappfoundation.site.suggestions.SuggestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** "Get started" checklist for a signed-in customer, computed from real activity. */
@Service
public class GetStartedService {

    private final OrderRepository orderRepository;
    private final BookHuntRepository bookHuntRepository;
    private final StudyListItemRepository studyListItemRepository;
    private final SuggestionRepository suggestionRepository;
    private final SiteReviewLookupRepository reviewLookupRepository;
    private final SiteFeedbackLookupRepository feedbackLookupRepository;
    private final UserAddressRepository userAddressRepository;

    public GetStartedService(OrderRepository orderRepository, BookHuntRepository bookHuntRepository,
                             StudyListItemRepository studyListItemRepository, SuggestionRepository suggestionRepository,
                             SiteReviewLookupRepository reviewLookupRepository,
                             SiteFeedbackLookupRepository feedbackLookupRepository,
                             UserAddressRepository userAddressRepository) {
        this.orderRepository = orderRepository;
        this.bookHuntRepository = bookHuntRepository;
        this.studyListItemRepository = studyListItemRepository;
        this.suggestionRepository = suggestionRepository;
        this.reviewLookupRepository = reviewLookupRepository;
        this.feedbackLookupRepository = feedbackLookupRepository;
        this.userAddressRepository = userAddressRepository;
    }

    public record Item(String key, boolean done) {}

    public record GetStarted(List<Item> items, int doneCount, int total) {}

    @Transactional(readOnly = true)
    public GetStarted forUser(Integer userId) {
        boolean firstOrder = orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .anyMatch(o -> SiteConstants.BOOK_ORDER_WORKFLOW.equals(o.getWorkflowCode())
                        && o.getPaymentState() != PaymentState.FAILED);
        List<Item> items = List.of(
                new Item("first_order", firstOrder),
                new Item("first_hunt", bookHuntRepository.existsByUserId(userId)),
                new Item("study_list", studyListItemRepository.existsByUserId(userId)),
                new Item("feedback", feedbackLookupRepository.existsByUserId(userId)),
                new Item("review", reviewLookupRepository.existsByUserId(userId)),
                new Item("suggestion", suggestionRepository.existsByUserId(userId)),
                new Item("profile_address", !userAddressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId).isEmpty()));
        int done = (int) items.stream().filter(Item::done).count();
        return new GetStarted(items, done, items.size());
    }
}

package com.webappfoundation.site.getstarted;

import com.webappfoundation.model.OrderFeedback;
import org.springframework.data.repository.Repository;

/** Read-only lookup over the foundation's order feedback (separate from the fenced OrderFeedbackRepository). */
public interface SiteFeedbackLookupRepository extends Repository<OrderFeedback, Long> {

    boolean existsByUserId(Integer userId);
}

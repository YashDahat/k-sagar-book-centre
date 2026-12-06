package com.webappfoundation.site.getstarted;

import com.webappfoundation.model.ProductReview;
import org.springframework.data.repository.Repository;

/** Read-only lookup over the foundation's product reviews (separate from the fenced ProductReviewRepository). */
public interface SiteReviewLookupRepository extends Repository<ProductReview, Long> {

    boolean existsByUserId(Integer userId);
}

package com.webappfoundation.site.books;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookDetailRepository extends JpaRepository<BookDetail, Long> {

    Optional<BookDetail> findByProductId(Long productId);

    List<BookDetail> findByProductIdIn(Collection<Long> productIds);

    boolean existsByProductId(Long productId);
}

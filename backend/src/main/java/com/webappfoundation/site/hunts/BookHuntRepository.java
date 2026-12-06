package com.webappfoundation.site.hunts;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookHuntRepository extends JpaRepository<BookHunt, Long> {

    List<BookHunt> findByUserIdOrderByCreatedAtDesc(Integer userId);

    List<BookHunt> findAllByOrderByCreatedAtDesc();

    Optional<BookHunt> findByOrderId(Long orderId);

    boolean existsByUserId(Integer userId);
}

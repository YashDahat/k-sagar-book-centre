package com.webappfoundation.site.studylist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyListItemRepository extends JpaRepository<StudyListItem, Long> {

    List<StudyListItem> findByUserIdOrderByCreatedAtDesc(Integer userId);

    Optional<StudyListItem> findByUserIdAndProductId(Integer userId, Long productId);

    boolean existsByUserId(Integer userId);
}

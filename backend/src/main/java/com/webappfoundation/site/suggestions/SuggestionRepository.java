package com.webappfoundation.site.suggestions;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {

    List<Suggestion> findByShowPublicTrueAndStatusInOrderByUpdatedAtDesc(Collection<SuggestionStatus> statuses);

    List<Suggestion> findByUserIdOrderByCreatedAtDesc(Integer userId);

    List<Suggestion> findAllByOrderByCreatedAtDesc();

    boolean existsByUserId(Integer userId);
}

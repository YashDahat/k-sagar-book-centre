package com.webappfoundation.site.books;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShelfRepository extends JpaRepository<Shelf, Long> {

    Optional<Shelf> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Shelf> findByActiveTrueOrderBySortOrderAsc();

    List<Shelf> findAllByOrderBySortOrderAsc();
}

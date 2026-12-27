package com.skyaddition.repository;

import com.skyaddition.model.DevUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DevUpdateRepository extends JpaRepository<DevUpdate, Long> {
    Optional<DevUpdate> findBySlug(String slug);
    Optional<DevUpdate> findBySlugAndPublishedTrue(String slug);
    boolean existsBySlug(String slug);
    List<DevUpdate> findByPublishedTrueOrderByPublishedAtDesc();
    List<DevUpdate> findAllByOrderByPublishedAtDesc();
}

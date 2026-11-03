package com.memex.jarvi.Repository;

import com.memex.jarvi.Entities.StoredDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoredDocumentRepository extends JpaRepository<StoredDocument, Long> {


    boolean existsBySourceIgnoreCase(String source);

    boolean existsByUserIdAndSource(Long userId, String source);

    Optional<StoredDocument> findByUserIdAndSourceIgnoreCase(
            Long userId,
            String source
    );
    List<StoredDocument> findByUserId(Long userId);
}

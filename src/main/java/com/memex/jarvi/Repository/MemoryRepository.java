package com.memex.jarvi.Repository;

import com.memex.jarvi.Entities.Memory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemoryRepository extends JpaRepository<Memory, Long> {


    List<Memory> findByUserId(Long userId);

    Optional<Memory> findByUserIdAndContentIgnoreCase(Long userId, String content);
    Optional<Memory> findByUserIdAndMemoryKey(Long userId, String memoryKey);




}

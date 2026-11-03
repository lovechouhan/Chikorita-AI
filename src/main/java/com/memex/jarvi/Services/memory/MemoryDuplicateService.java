package com.memex.jarvi.Services.memory;


import com.memex.jarvi.Entities.Memory;
import com.memex.jarvi.Repository.MemoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MemoryDuplicateService {

    private final MemoryRepository memoryRepository;

    public Optional<Memory> findDuplicate(
            Long userId,
            String fact
    ){

        return memoryRepository.findByUserIdAndContentIgnoreCase(
                userId,
                fact.trim()
        );
    }

}
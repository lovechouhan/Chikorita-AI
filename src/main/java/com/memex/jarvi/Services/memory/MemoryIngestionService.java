package com.memex.jarvi.Services.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.memex.jarvi.DTO.MemoryClassification;
import com.memex.jarvi.DTO.MemoryDecision;
import com.memex.jarvi.DTO.RememberFactRequest;
import com.memex.jarvi.Entities.Memory;
import com.memex.jarvi.Enums.MemoryScope;
import com.memex.jarvi.Repository.MemoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service

public class MemoryIngestionService {


    private final MemoryRepository memoryRepository;
    private final MemoryDecisionService memoryDecisionService;
    @Qualifier("memoryVectorStore")
    private final VectorStore memoryVectorStore;

    private final MemoryClassificationService classificationService ;

    public MemoryIngestionService(MemoryRepository memoryRepository, MemoryDecisionService memoryDecisionService, @Qualifier("memoryVectorStore") VectorStore memoryVectorStore, MemoryClassificationService classificationService) {
        this.memoryRepository = memoryRepository;
        this.memoryVectorStore = memoryVectorStore;
        this.memoryDecisionService = memoryDecisionService;
        this.classificationService = classificationService;
    }

@Transactional
    public MemoryDecision.Action saveMemory(Long userId, RememberFactRequest request) throws JsonProcessingException {



        MemoryClassification classification =
                classificationService.classify(
                        request.fact()
                );

        Optional<Memory> existing =
                memoryRepository
                        .findByUserIdAndMemoryKey(
                                userId,
                                classification.getMemoryKey()
                        );

        if(existing.isPresent()
                &&
                existing.get().getContent()
                        .equalsIgnoreCase(request.fact()))
        {
            return MemoryDecision.Action.IGNORE;
        }


        if(existing.isPresent())
        {
            updateMemory(existing.get().getId(), request, classification);
            return MemoryDecision.Action.UPDATE;
        }
        insertMemory(userId,request,classification);
        return MemoryDecision.Action.INSERT;
    }
@Transactional
    private void updateMemory(
            Long memoryId,
            RememberFactRequest request,
            MemoryClassification classification
    ) {

        // 1. Old memory fetch
        Memory memory = memoryRepository.findById(memoryId)
                .orElseThrow(() ->
                        new RuntimeException("Memory not found : " + memoryId));

        // 2. Delete OLD vector first
        deleteVectorByMemoryId(memoryId);

        // 3. Update MySQL
        memory.setContent(request.fact());
        memory.setCategory(request.category());
        memory.setImportance(request.importance());



        memory.setMemoryKey(
                classification.getMemoryKey()
        );

        Memory updatedMemory =
                memoryRepository.save(memory);

        // 4. Insert updated vector
        Document updatedDocument =
                Document.builder()
                        .id(updatedMemory.getId().toString())   // Same ID
                        .text(updatedMemory.getContent())
                        .metadata(
                                Map.of(
                                        "memoryId", updatedMemory.getId().toString(),
                                        "userId", updatedMemory.getUserId().toString(),
                                        "category", updatedMemory.getCategory().name(),
                                        "importance", updatedMemory.getImportance().name(),
                                        "scope", updatedMemory.getScope().name()
                                )
                        )
                        .build();

        memoryVectorStore.add(
                List.of(updatedDocument)
        );

        System.out.println("Memory Updated Successfully.");
    }


@Transactional
    private void insertMemory(Long userId,
                              RememberFactRequest request,
                              MemoryClassification classification)
    {
        Optional<Memory> existingMemory =
                memoryRepository
                        .findByUserIdAndContentIgnoreCase(
                                userId,
                                request.fact()
                        );

        if(existingMemory.isPresent()){
            return;
        }

        Memory memory = Memory.builder()
                .userId(userId)
                .content(request.fact())
                .memoryKey(
                        classification.getMemoryKey()
                )
                .scope(MemoryScope.LONG_TERM)
                .createdAt(LocalDateTime.now())
                .importance(request.importance())
                .category(request.category())
                .build();

        Memory savedMemory =
                memoryRepository.save(memory);

        Document doc =
                Document.builder()
                        .id(savedMemory.getId().toString())
                        .text(savedMemory.getContent())
                        .metadata(
                                Map.of(
                                        "memoryId", savedMemory.getId().toString(),
                                        "userId", userId.toString(),
                                        "memoryKey", savedMemory.getMemoryKey(),
                                        "category", request.category().name(),
                                        "importance", request.importance().name(),
                                        "scope", MemoryScope.LONG_TERM.name()
                                )
                        )
                        .build();

        memoryVectorStore.add(List.of(doc));
    }

@Transactional
    public boolean deleteMemory(
            Long userId,
            String memoryKey
    ) {

        Optional<Memory> memoryOpt =
                memoryRepository
                        .findByUserIdAndMemoryKey(
                                userId,
                                memoryKey
                        );

        System.out.println(
                memoryRepository
                        .findByUserIdAndMemoryKey(
                                userId,
                                memoryKey
                        )
        );


        if(memoryOpt.isEmpty()) {
            return false;
        }

        Memory memory = memoryOpt.get();

        deleteVectorByMemoryId(memory.getId());

        memoryRepository.delete(memory);


        return true;
    }


    public List<Memory> getAllMemories(
            Long userId
    ){
        return memoryRepository
                .findByUserId(userId);
    }

    private void deleteVectorByMemoryId(Long memoryId) {
        memoryVectorStore.delete(
//                {new FilterExpressionBuilder()
//                        .eq("memoryId", memoryId.toString())
//                        .build()}  // for  CHROMA DB
                List.of(memoryId.toString())
        );
    }
}

package com.memex.jarvi.Services.memory;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemoryRetrievalService {
    @Autowired
    @Qualifier("memoryVectorStore")
    private VectorStore memoryVectorStore;

    public List<Document> retrieveRelevantChunks(Long userId, String query, int topK) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .filterExpression(
                        new FilterExpressionBuilder()
                                .eq("userId", userId.toString())
                                .build()
                )
                .build();
        return memoryVectorStore.similaritySearch(request);
    }
}

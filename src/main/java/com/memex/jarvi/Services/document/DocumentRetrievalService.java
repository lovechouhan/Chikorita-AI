package com.memex.jarvi.Services.document;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentRetrievalService {

    @Autowired
    @Qualifier("documentVectorStore")
    private VectorStore documentVectorStore;

    public List<Document> retrieveRelevantChunks(String query, int k,String userId) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(k)
                .filterExpression("userId == '" + userId + "'")
                .build();
        return documentVectorStore.similaritySearch(request);
    }



}

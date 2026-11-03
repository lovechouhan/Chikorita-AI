package com.memex.jarvi.config;

import org.springframework.ai.chroma.vectorstore.ChromaApi;
import org.springframework.ai.chroma.vectorstore.ChromaVectorStore;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VectorStoreConfig {
    @Bean
    @Qualifier("documentVectorStore")
    public VectorStore documentVectorStore(
            ChromaApi chromaApi,
            @Qualifier("ollamaEmbeddingModel")
            EmbeddingModel embeddingModel
    ) {

        return ChromaVectorStore.builder(
                        chromaApi,
                        embeddingModel
                )
                .collectionName("jarvi_docs")
                .initializeSchema(true)
                .build();
    }

    @Bean
    @Qualifier("memoryVectorStore")
    public VectorStore memoryVectorStore(
            ChromaApi chromaApi,
            @Qualifier("ollamaEmbeddingModel")
            EmbeddingModel embeddingModel
    ) {

        return ChromaVectorStore.builder(
                        chromaApi,
                        embeddingModel
                )
                .collectionName("jarvi_memory")
                .initializeSchema(true)
                .build();
    }
}
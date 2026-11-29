package com.memex.jarvi.config;

//import org.springframework.ai.chroma.vectorstore.ChromaApi;
//import org.springframework.ai.chroma.vectorstore.ChromaVectorStore;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
//import org.springframework.ai.vectorstore.pinecone.PineconeVectorStore;
import org.springframework.ai.vectorstore.pinecone.PineconeVectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class VectorStoreConfig {
//  @Bean
//    @Qualifier("documentVectorStore")
//    public VectorStore documentVectorStore(
//            ChromaApi chromaApi,
//            @Qualifier("ollamaEmbeddingModel")
//            EmbeddingModel embeddingModel
//    ) {
//
//        return ChromaVectorStore.builder(
//                        chromaApi,
//                        embeddingModel
//                )
//                .collectionName("jarvi_docs")
//                .initializeSchema(true)
//                .build();
//    }
//
//    @Bean
//    @Qualifier("memoryVectorStore")
//    public VectorStore memoryVectorStore(
//            ChromaApi chromaApi,
//            @Qualifier("ollamaEmbeddingModel")
//            EmbeddingModel embeddingModel
//    ) {
//
//        return ChromaVectorStore.builder(
//                        chromaApi,
//                        embeddingModel
//                )
//                .collectionName("jarvi_memory")
//                .initializeSchema(true)
//                .build();
//    }




    @Value("${PINECONE_API_KEY}")
    private String pineconeApiKey;

    private static final String INDEX_NAME = "chikorita-memory";

    @Bean
    public VectorStore documentVectorStore(
            @Qualifier("ollamaEmbeddingModel")
            EmbeddingModel embeddingModel) {

        return PineconeVectorStore.builder(embeddingModel)
                .apiKey(pineconeApiKey)
                .indexName(INDEX_NAME)
                .namespace("chikorita_docs")
                .build();
    }

    @Bean
    public VectorStore memoryVectorStore(
            @Qualifier("ollamaEmbeddingModel")
            EmbeddingModel embeddingModel) {

        return PineconeVectorStore.builder(embeddingModel)
                .apiKey(pineconeApiKey)
                .indexName(INDEX_NAME)
                .namespace("chikorita_memory")
                .build();
    }




}
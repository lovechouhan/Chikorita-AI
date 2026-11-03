package com.memex.jarvi.Services.document;

import com.memex.jarvi.Entities.StoredDocument;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Exceptions.DocumentAlreadyExistsException;
import com.memex.jarvi.Exceptions.DocumentDeleteException;
import com.memex.jarvi.Exceptions.DocumentNotFoundException;
import com.memex.jarvi.Exceptions.DocumentProcessingException;
import com.memex.jarvi.Repository.ChatMessageRepository;
import com.memex.jarvi.Repository.ChatSessionRepository;
import com.memex.jarvi.Repository.StoredDocumentRepository;
import com.memex.jarvi.Services.chat.ChatMessageService;

import com.memex.jarvi.Services.user.UserServices;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;


import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.FileSystemResource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.Map;


@Service
public class DocumentService {

    private final VectorStore documentVectorStore;
    private final ChatClient chatClient;

    private final ChatMessageService chatMessageService;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatSessionRepository chatSessionRepository;

    private final StoredDocumentRepository storedDocumentRepository;
    private final UserServices userServices;

    public DocumentService(
            @Qualifier("documentVectorStore") VectorStore documentVectorStore,
            @Qualifier("groqAI")
            ChatClient chatClient,
            ChatMessageService chatMessageService,
            ChatMessageRepository chatMessageRepository,
            ChatSessionRepository chatSessionRepository,

            StoredDocumentRepository storedDocumentRepository,
            UserServices userServices
            ) {

        this.documentVectorStore = documentVectorStore;
        this.chatClient = chatClient;
        this.chatMessageService = chatMessageService;
        this.chatMessageRepository = chatMessageRepository;
        this.chatSessionRepository = chatSessionRepository;

        this.storedDocumentRepository = storedDocumentRepository;
        this.userServices = userServices;
    }





//    Upload PDF file and add its content to the vector store
    @Transactional
    public void uploadPdf(MultipartFile file, User user)  {
        String fileName = file.getOriginalFilename();

        if(fileName == null || fileName.isBlank()){
            throw new DocumentProcessingException(
                    "Invalid file name"
            );
        }

        if (sourceExists(user.getId(), fileName)) {
            throw new DocumentAlreadyExistsException("File already uploaded.");
        }
        System.out.println("Uploading PDF...");

       try {
            File tempFile = File.createTempFile("upload-", ".pdf");
            file.transferTo(tempFile);

            PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(tempFile));
            List<Document> docs = reader.get();
            System.out.println("TOTAL DOCS = " + docs.size());

//        Chunking of data for faster and accurate response
            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> chunks = splitter.apply(docs); //Har large document/page ko split karta hai into smaller chunks.

            for (Document d : chunks) {
                System.out.println("===== PDF TEXT START =====");
                System.out.println(d.getText());
                System.out.println("===== PDF TEXT END =====");
            }

            int i = 1;
            for (Document d : chunks) {
                d.getMetadata().put("source", file.getOriginalFilename());
                d.getMetadata().put("chunkNo", i++);
                d.getMetadata().put("userId", user.getId().toString());
            }

            System.out.println("ADDING DOCS TO CHROMA");
            documentVectorStore.add(chunks);
            storedDocumentRepository.save(new StoredDocument(fileName, chunks.size(), user));
            System.out.println("DOCS ADDED");
            if (!tempFile.delete()) {
                tempFile.deleteOnExit();
            }
        } catch (Exception e) {
           throw new DocumentProcessingException("Failed to process PDF",e);
       }
    }

//    Delete all documents from the vector store
@Transactional
public void clearDocs(Long userId) {

    List<StoredDocument> documents =
            storedDocumentRepository.findByUserId(userId);

    for (StoredDocument document : documents) {
        deleteVectorsBySource(
                document.getSource(),
                userId.toString()
        );
    }

    storedDocumentRepository.deleteAll(documents);
}

//    Get all unique sources of documents in the vector store
public List<String> getSources(Long userId) {
    return storedDocumentRepository.findByUserId(userId)
            .stream()
            .map(StoredDocument::getSource)
            .toList();
}

//    Delete documents from the vector store based on the source (file name)
    @Transactional
    public void deleteBySourceAndUser(String fileName, User user) {

        if (!sourceExists(user.getId(), fileName )) { // Assuming userId is 1L for this check, adjust as needed
            throw new DocumentNotFoundException(
                    fileName + " not found"
            );
        }
        try{
            deleteVectorsBySource(fileName, user.getId().toString());
            storedDocumentRepository
                    .findByUserIdAndSourceIgnoreCase(user.getId(), fileName)
                    .ifPresent(storedDocumentRepository::delete);
        } catch (Exception e) {
            throw new DocumentDeleteException("An Error Occurred while Deleting you Document please try after some time.", e);
        }
    }

//    Get statistics about the documents in the vector store (number of files and chunks)
public Map<String, Object> getStats(Long userId) {
    List<StoredDocument> documents =
            storedDocumentRepository.findByUserId(userId);

    return Map.of(
            "files", documents.size(),
            "chunks", documents.stream()
                    .mapToInt(StoredDocument::getChunkCount)
                    .sum()
    );
}



//    Avoid Duplicate Uploads
public boolean sourceExists(Long userId, String fileName) {
    return fileName != null &&
            storedDocumentRepository.existsByUserIdAndSource(
                    userId,
                    fileName
            );
}


//    Method for Folder Watcher Service to directly upload PDF from file without using MultipartFile
    @Transactional
    public void uploadPdfFromFile(File file, User user) {
        String email = user.getEmail();
       String fileName = file.getName();
        if(fileName == null || fileName.isBlank()){
            throw new DocumentProcessingException(
                    "Invalid file name"
            );
        }
        if (sourceExists(user.getId(), fileName)) {
            throw new DocumentAlreadyExistsException("File already uploaded.");
        }

        User u = userServices.findUserByEmail(email);
        if (u == null) {
            throw new IllegalStateException("Authenticated user not found in the database.");
        }
        if (storedDocumentRepository.existsByUserIdAndSource(
                u.getId(), file.getName())) {
            throw new DocumentAlreadyExistsException(
                    "File already uploaded: " + file.getName()
            );
        }
        try{
            PagePdfDocumentReader reader =
                    new PagePdfDocumentReader(new FileSystemResource(file));

            List<Document> docs = reader.get();

            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> chunks = splitter.apply(docs);

            for (Document d : chunks) {
                d.getMetadata().put("source", file.getName());
                d.getMetadata().put("userId", u.getId().toString());

            }

            documentVectorStore.add(chunks);
            storedDocumentRepository.save(new StoredDocument(file.getName(), chunks.size(), u));
        } catch (Exception e) {
            throw new DocumentProcessingException("An error occurred while processing the PDF file.", e);
        }
    }

    private void deleteVectorsBySource(String fileName, String userId) {
        documentVectorStore.delete(
                new FilterExpressionBuilder()
                        .and(
                                new FilterExpressionBuilder()
                                        .eq("source", fileName),
                                new FilterExpressionBuilder()
                                        .eq("userId", userId)
                        )
                        .build()
        );
    }


    public boolean sourceExists2(String fileName, User user) {
        return sourceExists(user.getId(), fileName);
    }

    // Fetch all documents of a particular user
    public List<Map<String, Object>> getDocuments(Long userId) {

        List<StoredDocument> documents =
                storedDocumentRepository.findByUserId(userId);

        return documents.stream()
                .map(document -> Map.<String, Object>of(
                        "id", document.getId(),
                        "source", document.getSource(),
                        "chunkCount", document.getChunkCount(),
                        "uploadedAt", document.getUploadedAt()
                ))
                .toList();
    }
}

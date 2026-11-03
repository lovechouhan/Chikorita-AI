package com.memex.jarvi.tool;

import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.document.DocumentRetrievalService;
import com.memex.jarvi.Services.document.DocumentService;
import com.memex.jarvi.Services.user.UserServices;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SearchDocumentTool {

    private final DocumentRetrievalService documentRetrievalService;
    private final UserServices userServices;
    @Tool(
                description = """
    Search the uploaded documents.
    
    Use this tool whenever the user asks questions that
    may be answered using uploaded PDFs or documents.
    
    Do not use this tool for personal memory or general knowledge.
    """
    )
    public String searchDocuments(String query) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        String userId = user.getId().toString();


        List<Document> docs = documentRetrievalService.retrieveRelevantChunks(query,5,userId);
        if (docs.isEmpty()) {
            return "NO_DOCUMENT_FOUND";
        }

        return docs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));
    }
}

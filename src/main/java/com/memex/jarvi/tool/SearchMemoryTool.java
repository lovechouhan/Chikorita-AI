package com.memex.jarvi.tool;

import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.memory.MemoryRetrievalService;

import com.memex.jarvi.Services.user.UserServices;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;


import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@ToString
public class SearchMemoryTool {

    private final MemoryRetrievalService memoryRetrievalService;
    private final UserServices userServices;

            @Tool(
                    description = """
        Search the user's long-term memories.
        
        Use this tool whenever the user asks about
        their identity,
        their preferences,
        their goals,
        their projects,
        their background,
        or anything they have shared previously.
        """
            )
        public String searchMemory(
                    String query,
                    ToolContext context
        ) {
                System.out.println(context);


                Authentication authentication =
                        SecurityContextHolder.getContext().getAuthentication();

                String email = authentication.getName();

                User user = userServices.findUserByEmail(email);

                Long userId = user.getId();

                List<Document> docs =
                       memoryRetrievalService.retrieveRelevantChunks(userId,query,5);
                if(docs.isEmpty()){ return "NO_MEMORY_FOUND";}

                System.out.println("================================");
                System.out.println("SearchMemoryTool Hai JII !!");
                System.out.println(query);
                System.out.println("================================");
                return docs.stream()
                        .map(Document::getText)
                        .collect(Collectors.joining("\n"));
        }
}

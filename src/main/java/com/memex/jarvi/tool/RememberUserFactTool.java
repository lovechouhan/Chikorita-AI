package com.memex.jarvi.tool;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.memex.jarvi.DTO.MemoryDecision;
import com.memex.jarvi.DTO.RememberFactRequest;
import com.memex.jarvi.Entities.Memory;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.memory.MemoryIngestionService;
import com.memex.jarvi.Services.user.UserServices;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RememberUserFactTool {

    private final MemoryIngestionService memoryIngestionService;
    private final UserServices userServices;

    @Tool(
                    description = """
        Save durable user information for future conversations.
        
        Use this tool only when the user explicitly shares
        information that should be remembered,
        such as identity, preferences, goals,
        skills, projects or background.
        
        Never use this tool for temporary requests.
        """
    )
    public String rememberUserFact(RememberFactRequest request, ToolContext toolContext) throws JsonProcessingException {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        Long userId = user.getId();



        System.out.println("================================");
        System.out.println("RememberUserFactTool Hai JII !!");
        System.out.println(request);
        System.out.println("================================");

        MemoryDecision.Action action =
                memoryIngestionService.saveMemory(userId, request);

        switch (action) {

            case INSERT:
                return "Memory stored";

            case UPDATE:
                return "Memory updated";

            case IGNORE:
                return "Memory already exists";
        }

        return null;
    }
}

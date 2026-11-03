package com.memex.jarvi.tool;

import com.memex.jarvi.Entities.Memory;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.memory.MemoryIngestionService;
import com.memex.jarvi.Services.user.UserServices;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.List;

@Component
public class ListMemoryTool {

    private final MemoryIngestionService memoryService;
    private final UserServices userServices;

    public ListMemoryTool(
            MemoryIngestionService memoryService,
            UserServices userServices
    ) {
        this.memoryService = memoryService;
        this.userServices = userServices;
    }

    @Tool(
            name = "listMemory",
            description = """
            Returns all stored memories
            about the current user.
            """
    )
    public String listMemories(ToolContext toolContext) {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        Long userId = user.getId();
        List<Memory> memories =
                memoryService.getAllMemories(userId);

        if(memories.isEmpty()){
            return "No memories found.";
        }

        StringBuilder sb =
                new StringBuilder();

        for(Memory m : memories){

            sb.append("- ")
                    .append(m.getMemoryKey())
                    .append(" : ")
                    .append(m.getContent())
                    .append("\n");
        }

        System.out.println("ListMemoryTool Hai JII !!");

        return sb.toString();
    }
}

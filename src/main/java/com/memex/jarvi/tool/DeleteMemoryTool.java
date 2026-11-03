package com.memex.jarvi.tool;

import com.memex.jarvi.DTO.MemoryClassification;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.memory.MemoryClassificationService;
import com.memex.jarvi.Services.memory.MemoryIngestionService;
import com.memex.jarvi.Services.user.UserServices;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Component
public class DeleteMemoryTool {

    private final MemoryIngestionService memoryService;
    private final MemoryClassificationService classificationService;
    private final UserServices userServices;
    public DeleteMemoryTool(
            MemoryIngestionService memoryService,
            MemoryClassificationService classificationService,
            UserServices userServices
    ) {
        this.memoryService = memoryService;
        this.classificationService = classificationService;
        this.userServices = userServices;
    }

    @Tool(
            name = "deleteMemory",
            description = """
                    Delete a stored memory.
                    
                                       Use when user wants to:
                                       - forget something
                                       - remove memory
                                       - delete memory
                                       - clear preference
                                       - reset remembered information
                                       - stop remembering a fact
            """
    )
    public String deleteMemory(
            String memoryKey, ToolContext toolContext
    ){
        System.out.println("DELETE KEY = " + memoryKey);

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


        System.out.println("RAW = " + memoryKey);

        MemoryClassification classification =
                classificationService.classify(memoryKey);

        System.out.println("CLASSIFIED = " +
                classification.getMemoryKey());

        boolean deleted =
                memoryService.deleteMemory(
                        userId,
                        classification.getMemoryKey()
                );

        System.out.println("deleteMemory tool hai Jii");
        if(deleted){
            return "Memory deleted successfully.";
        }


        return "Memory not found.";
    }
}

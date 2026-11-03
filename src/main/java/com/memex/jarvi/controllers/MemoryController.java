package com.memex.jarvi.controllers;

import com.memex.jarvi.Entities.Memory;
import com.memex.jarvi.Entities.User;
import com.memex.jarvi.Services.memory.MemoryIngestionService;
import com.memex.jarvi.Services.user.UserServices;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/memory")
public class MemoryController {

    private final MemoryIngestionService memoryService;
    private final UserServices userServices;

    public MemoryController(
            MemoryIngestionService memoryService,
            UserServices userServices
    ) {
        this.memoryService = memoryService;
        this.userServices = userServices;
    }

    // GET ALL MEMORIES
    @GetMapping
    public ResponseEntity<?> getAllMemories(
            Authentication authentication
    ) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User not found");
        }

        List<Memory> memories =
                memoryService.getAllMemories(user.getId());

        List<Map<String, Object>> response = new ArrayList<>();

        for (Memory memory : memories) {

            Map<String, Object> data = new LinkedHashMap<>();

            data.put("id", memory.getId());
            data.put("content", memory.getContent());
            data.put("category", memory.getCategory());
            data.put("scope", memory.getScope());
            data.put("importance", memory.getImportance());
            data.put("memoryKey", memory.getMemoryKey());
            data.put("createdAt", memory.getCreatedAt());

            response.add(data);
        }

        return ResponseEntity.ok(response);
    }

    // DELETE MEMORY
    @DeleteMapping
    public ResponseEntity<?> deleteMemory(
            @RequestParam String memoryKey,
            Authentication authentication
    ) {

        String email = authentication.getName();

        User user = userServices.findUserByEmail(email);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User not found");
        }

        boolean deleted = memoryService.deleteMemory(
                user.getId(),
                memoryKey
        );

        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Memory not found");
        }

        return ResponseEntity.ok(
                "Memory deleted successfully."
        );
    }
}
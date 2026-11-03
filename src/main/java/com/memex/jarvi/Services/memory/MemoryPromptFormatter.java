package com.memex.jarvi.Services.memory;

import com.memex.jarvi.Entities.Memory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemoryPromptFormatter {
    public String format(List<Memory> memories) {

        if (memories == null || memories.isEmpty()) {
            return "No existing memories found.";
        }

        StringBuilder sb = new StringBuilder();

        sb.append("Existing Long-Term Memories\n");
        sb.append("----------------------------------------\n\n");

        for (Memory memory : memories) {

            sb.append("Memory ID: ")
                    .append(memory.getId())
                    .append("\n");

            sb.append("Category: ")
                    .append(memory.getCategory())
                    .append("\n");

            sb.append("Importance: ")
                    .append(memory.getImportance())
                    .append("\n");

            sb.append("Content:\n")
                    .append(memory.getContent())
                    .append("\n\n");

            sb.append("----------------------------------------\n\n");

        }

        return sb.toString();
    }
}

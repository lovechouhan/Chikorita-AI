package com.memex.jarvi.DTO;

import com.memex.jarvi.Enums.Importance;
import com.memex.jarvi.Enums.MemoryCategory;
import org.springframework.ai.tool.annotation.ToolParam;

public record RememberFactRequest(


        @ToolParam(description = "Fact to remember")
        String fact,

        @ToolParam(description = "Memory category")
        MemoryCategory category,

        @ToolParam(description = "Importance")
        Importance importance

) {}


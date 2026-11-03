package com.memex.jarvi.tool;

import com.memex.jarvi.Services.chat.TavilySearchService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class WebSearchTool {

    private final TavilySearchService tavilySearchService;

    public WebSearchTool(
            TavilySearchService tavilySearchService
    ) {
        this.tavilySearchService = tavilySearchService;
    }

    @Tool(
            description = "Search current public information from the web."
    )
    public String webSearch( @ToolParam(description = "The web search query") String query) {

        System.out.println(
                "WebSearchTool Hai Jii : " + query
        );

        return tavilySearchService.search(query);
    }
}
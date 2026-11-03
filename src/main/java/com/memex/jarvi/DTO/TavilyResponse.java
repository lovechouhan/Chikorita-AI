package com.memex.jarvi.DTO;

import java.util.List;

public record TavilyResponse(
        List<TavilyResult> results
) {}

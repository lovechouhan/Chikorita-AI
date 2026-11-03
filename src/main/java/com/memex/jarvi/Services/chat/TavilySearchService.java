package com.memex.jarvi.Services.chat;

import com.memex.jarvi.DTO.TavilyResponse;
import com.memex.jarvi.DTO.TavilyResult;
import com.memex.jarvi.Exceptions.WebSearchException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TavilySearchService {

    @Value("${tavily.api.key}")
    private String apiKey;

    private final WebClient webClient =
            WebClient.builder()
                    .baseUrl("https://api.tavily.com")
                    .build();

    public String search(String query) {

        Map<String,Object> body = Map.of(
                "api_key", apiKey,
                "query", query,
                "max_results", 3
        );

        TavilyResponse response;

        try{
            response = webClient.post()
                    .uri("/search")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(TavilyResponse.class)
                    .block();
        } catch (Exception e) {
            throw new WebSearchException("Web search service unavailable",e);
        }

            if (response == null ||
                    response.results() == null ||
                    response.results().isEmpty()) {
                return "No results found";
            }

            StringBuilder sb = new StringBuilder();

            return response.results()
                    .stream()
                    .limit(3)
                    .map(result -> """
                            TITLE: %s
                            URL: %s
                            CONTENT: %s
                            """
                            .formatted(
                                    result.title(),
                                    result.url(),
                                    result.content()
                            ))
                    .collect(Collectors.joining(
                            "\n\n====================\n\n"
                    ));


    }
}
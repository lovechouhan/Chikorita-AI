package com.memex.jarvi.Services.memory;

import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.regex.Pattern;

@Service
public class RewriteDecisionService {

    private static final Set<String> FOLLOWUP_PHRASES = Set.of(
            "who was",
            "what was",
            "when was",
            "where was",
            "how many",
            "how much",
            "which one"
    );

    private static final Set<String> FOLLOWUP_KEYWORDS = Set.of(
            "age",
            "height",
            "weight",
            "wife",
            "husband",
            "children",
            "parents",
            "career",
            "salary",
            "net worth",
            "population",
            "capital",
            "location",
            "price",
            "score",
            "runs",
            "wickets",
            "winner",
            "man of the match"
    );

    private static final Pattern PRONOUN_PATTERN =
            Pattern.compile(
                    "\\b(he|she|his|her|hers|him|it|its|they|them|their|theirs|this|that|these|those)\\b",
                    Pattern.CASE_INSENSITIVE
            );

    public boolean shouldRewrite(String query) {

        if (query == null || query.isBlank()) {
            return false;
        }

        String q = query.trim().toLowerCase();

        // Rule 1 : Pronouns
        if (PRONOUN_PATTERN.matcher(q).find()) {
            return true;
        }

        // Rule 2 : Very short follow-up
        if (q.split("\\s+").length <= 2
                && FOLLOWUP_KEYWORDS.contains(q.replace("?", ""))) {
            return true;
        }

        // Rule 3 : Conversational follow-ups
        if (q.startsWith("what about")
                || q.startsWith("how about")
                || q.startsWith("and ")
                || q.startsWith("also ")
                || q.startsWith("then ")) {
            return true;
        }

        // Rule 4 : WH question + pronoun
        if ((q.startsWith("where")
                || q.startsWith("when")
                || q.startsWith("why")
                || q.startsWith("how")
                || q.startsWith("what"))
                && PRONOUN_PATTERN.matcher(q).find()) {
            return true;
        }

        // Rule 5 : Common follow-up phrases
        for (String phrase : FOLLOWUP_PHRASES) {
            if (q.startsWith(phrase)
                    && q.split("\\s+").length <= 8) {
                return true;
            }
        }

        // Rule 6 : Short query containing follow-up keywords
        if (q.split("\\s+").length <= 8) {

            for (String keyword : FOLLOWUP_KEYWORDS) {

                if (q.contains(keyword)) {
                    return true;
                }
            }
        }

        return false;
    }
}

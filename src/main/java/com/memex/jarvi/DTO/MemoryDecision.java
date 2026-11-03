package com.memex.jarvi.DTO;

public record MemoryDecision(

        Action action,
        Long memoryId,
        String reason

) {

    public enum Action{
        INSERT,
        UPDATE,
        IGNORE
    }

}

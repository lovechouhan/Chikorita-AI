package com.memex.jarvi.Entities;

import com.memex.jarvi.Enums.Importance;
import com.memex.jarvi.Enums.MemoryCategory;
import com.memex.jarvi.Enums.MemoryScope;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Memory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Column(length = 2000)
    private String content;

    @Enumerated(EnumType.STRING)
    private MemoryCategory category;

    @Enumerated(EnumType.STRING)
    private MemoryScope scope;

    @Enumerated(EnumType.STRING)
    private Importance importance;

    @Column(name = "memory_key")
    private String memoryKey;

    private LocalDateTime createdAt;
}
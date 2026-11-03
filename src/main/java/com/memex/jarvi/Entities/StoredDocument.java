package com.memex.jarvi.Entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "stored_document",  uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "source"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StoredDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private int chunkCount;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;




    public StoredDocument(String fileName, int size, User user) {
        this.source = fileName;
        this.chunkCount = size;
        this.uploadedAt = LocalDateTime.now();
        this.user = user;
    }
}

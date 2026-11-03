package com.memex.jarvi.Entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Entity
@AllArgsConstructor
@NoArgsConstructor
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /**
     * Stable identity for a user across logins.
     * Unique so that /user/login can never mint a second account for the
     * same person - a duplicate row would orphan every stored Memory,
     * because Memory rows are linked by userId.
     */
    @Column(nullable = false, unique = true)
    private String email;

//    @Column(nullable = false)
    private String password;


    private String role = "USER";

    private String folderPath;

}

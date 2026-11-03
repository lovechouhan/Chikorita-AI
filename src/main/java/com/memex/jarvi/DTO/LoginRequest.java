package com.memex.jarvi.DTO;

import lombok.Data;

@Data
public class LoginRequest {

    private String email;
    private String password;
}
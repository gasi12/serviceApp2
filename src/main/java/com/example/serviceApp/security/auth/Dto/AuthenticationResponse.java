package com.example.serviceApp.security.auth.Dto;

import com.example.serviceApp.security.User.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationResponse {
    private String token;
    private String refreshToken;
    private String username;
    private String firstName;
    private String lastName;
    private Role role;

}

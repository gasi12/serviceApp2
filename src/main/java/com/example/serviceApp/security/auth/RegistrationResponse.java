package com.example.serviceApp.security.auth;


import com.example.serviceApp.security.auth.Dto.RegistrationStatus;
import lombok.*;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class RegistrationResponse {
    private RegistrationStatus status;

}
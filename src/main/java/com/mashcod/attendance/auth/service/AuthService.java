package com.mashcod.attendance.auth.service;

import com.mashcod.attendance.auth.dto.AuthUserResponse;
import com.mashcod.attendance.auth.dto.LoginRequest;
import com.mashcod.attendance.auth.dto.LoginResponse;
import com.mashcod.attendance.persistence.entity.AppUser;
import com.mashcod.attendance.persistence.repository.AppUserRepository;
import com.mashcod.attendance.security.jwt.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository appUserRepository,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public LoginResponse login(LoginRequest loginRequest) {
        String email = loginRequest.getEmail().toLowerCase().trim();

        AppUser appUser = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid login credentials"));

        if (!"ACTIVE".equals(appUser.getStatus())) {
            throw new InvalidCredentialsException("Invalid login credentials");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, loginRequest.getPassword())
            );
        } catch (BadCredentialsException ex) {
            throw new InvalidCredentialsException("Invalid login credentials");
        }

        String accessToken = jwtService.generateToken(
                appUser.getEmail(),
                appUser.getRole(),
                appUser.getCompanyId() != null ? appUser.getCompanyId().toString() : null
        );

        AuthUserResponse user = new AuthUserResponse(
                appUser.getId(),
                appUser.getEmail(),
                appUser.getRole(),
                appUser.getCompanyId() != null ? appUser.getCompanyId().toString() : null
        );

        return new LoginResponse(accessToken, "Bearer", 900, user);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser(String email) {
        AppUser appUser = appUserRepository.findByEmail(email.toLowerCase().trim())
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
        return new AuthUserResponse(
                appUser.getId(),
                appUser.getEmail(),
                appUser.getRole(),
                appUser.getCompanyId() != null ? appUser.getCompanyId().toString() : null
        );
    }

    public static class InvalidCredentialsException extends RuntimeException {
        public InvalidCredentialsException(String message) {
            super(message);
        }
    }
}

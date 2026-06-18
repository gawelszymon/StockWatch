package com.zti.stockwatcher.service;

import com.zti.stockwatcher.api.dto.AuthDtos;
import com.zti.stockwatcher.events.TrackEvent;
import com.zti.stockwatcher.exception.ApiException;
import com.zti.stockwatcher.model.User;
import com.zti.stockwatcher.repository.UserRepository;
import com.zti.stockwatcher.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.util.Base64;

// Logika biznesowa uwierzytelniania:
// rejestracja, logowanie, odświeżanie tokenów oraz migracja legacy hashy haseł.
@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @TrackEvent("auth.register")
    public AuthResult register(AuthDtos.RegisterRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "Email already exists");
        });
        User user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);
        return toResult(saved);
    }

    @TrackEvent("auth.login")
    @Transactional
    public AuthResult login(AuthDtos.LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        boolean passwordValid = passwordEncoder.matches(request.password(), user.getPasswordHash());
        if (!passwordValid) {
            passwordValid = matchesLegacyPbkdf2(request.password(), user.getPasswordHash());
            if (passwordValid) {
                user.setPasswordHash(passwordEncoder.encode(request.password()));
                userRepository.save(user);
            }
        }

        if (!passwordValid) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return toResult(user);
    }

    @TrackEvent("auth.refresh")
    public AuthResult refresh(User user) {
        return toResult(user);
    }

    private AuthResult toResult(User user) {
        return new AuthResult(
                new AuthDtos.UserResponse(user.getId(), user.getEmail(), user.getCreatedAt()),
                jwtService.createAccessToken(user.getId()),
                jwtService.createRefreshToken(user.getId())
        );
    }

    public record AuthResult(
            AuthDtos.UserResponse user,
            String accessToken,
            String refreshToken
    ) {
    }

    private boolean matchesLegacyPbkdf2(String rawPassword, String storedHash) {
        try {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4 || !"pbkdf2_sha256".equals(parts[0])) {
                return false;
            }

            int rounds = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);

            PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, rounds, expected.length * 8);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] actual = factory.generateSecret(spec).getEncoded();
            return java.security.MessageDigest.isEqual(actual, expected);
        } catch (IllegalArgumentException | GeneralSecurityException ex) {
            return false;
        }
    }
}

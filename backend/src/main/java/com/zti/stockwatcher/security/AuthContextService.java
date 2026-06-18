package com.zti.stockwatcher.security;

import com.zti.stockwatcher.exception.ApiException;
import com.zti.stockwatcher.model.User;
import com.zti.stockwatcher.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// Serwis autoryzacji kontekstowej:
// zamienia token z cookie na obiekt User albo rzuca 401, jeśli token jest niepoprawny.
@Service
public class AuthContextService {
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthContextService(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    public User requireAccessUser(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        Long userId = jwtService.parseUserId(accessToken, "access");
        if (userId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized"));
    }

    public User requireRefreshUser(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        Long userId = jwtService.parseUserId(refreshToken, "refresh");
        if (userId == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized"));
    }
}

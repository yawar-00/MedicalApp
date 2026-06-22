package com.yawar.Auth_service.service;

import com.yawar.Auth_service.config.jwt.JwtUtil;
import com.yawar.Auth_service.dto.AuthResponse;
import com.yawar.Auth_service.dto.AuthRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final RestTemplate restTemplate;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public AuthResponse login(AuthRequest request) {
        if (request == null || isBlank(request.getEmail()) || isBlank(request.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and password are required");
        }

        var user = fetchUserByEmail(request.getEmail().trim());
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (!encoder.matches(
                request.getPassword(),
                user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        return new AuthResponse(
                jwtUtil.generateToken(user.getEmail()),
                user
        );
    }

    private com.yawar.Auth_service.dto.UserDTO fetchUserByEmail(String email) {
        String url = UriComponentsBuilder
                .fromUriString("http://USER-SERVICE/user/email/{email}")
                .buildAndExpand(email)
                .toUriString();

        try {
            return restTemplate.getForObject(url, com.yawar.Auth_service.dto.UserDTO.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "User service is unavailable. Please make sure UserService is running."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

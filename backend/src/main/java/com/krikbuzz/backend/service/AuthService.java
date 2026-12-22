package com.krikbuzz.backend.service;


import com.krikbuzz.backend.dto.AuthResponse;
import com.krikbuzz.backend.dto.SignupRequest;
import com.krikbuzz.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthResponse signup(SignupRequest request) {

    }
}

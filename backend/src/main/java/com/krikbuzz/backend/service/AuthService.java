package com.krikbuzz.backend.service;


import com.krikbuzz.backend.dto.AuthResponse;
import com.krikbuzz.backend.dto.SignupRequest;
import com.krikbuzz.backend.dto.UserResponse;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse signup(SignupRequest request) {

        String mail=request.getEmail();
        if(userRepository.existsByEmail(mail)){
            throw new IllegalArgumentException("Email already exists");
        }

        String pass=request.getPassword();
        String passwordHash=passwordEncoder.encode(pass);

        User user=new User(request.getName(),mail,passwordHash);
        User savedUser= userRepository.save(user);

        UserResponse userResponse = new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
        String token = jwtService.generateToken(savedUser);

        return new AuthResponse(token, userResponse);


    }
}

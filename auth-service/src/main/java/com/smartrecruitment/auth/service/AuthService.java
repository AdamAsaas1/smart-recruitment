package com.smartrecruitment.auth.service;

import com.smartrecruitment.auth.dto.RegisterRequest;
import com.smartrecruitment.auth.dto.UserResponse;
import com.smartrecruitment.auth.entity.User;
import com.smartrecruitment.auth.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest request) {
        // 1. l'email est-il déjà pris ?
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }

        // 2. créer l'utilisateur, avec le mot de passe haché
        User user = new User();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        // 3. enregistrer dans la base
        User saved = userRepository.save(user);

        // 4. répondre sans le mot de passe
        return new UserResponse(saved.getId(), saved.getEmail(), saved.getRole());
    }
}
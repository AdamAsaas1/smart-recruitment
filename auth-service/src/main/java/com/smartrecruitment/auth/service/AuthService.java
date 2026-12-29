package com.smartrecruitment.auth.service;

import com.smartrecruitment.auth.dto.RegisterRequest;
import com.smartrecruitment.auth.dto.UserResponse;
import com.smartrecruitment.auth.entity.Role;
import com.smartrecruitment.auth.entity.User;
import com.smartrecruitment.auth.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.smartrecruitment.auth.dto.LoginRequest;
import com.smartrecruitment.auth.dto.LoginResponse;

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

    public UserResponse register(RegisterRequest request) {
        // 1. l'email est-il déjà pris ?
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà utilisé");
        }

        // on ne peut pas s'inscrire soi-même comme administrateur
        if (request.role() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Inscription ADMIN interdite");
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
    public LoginResponse login(LoginRequest request) {
        // 1. chercher l'utilisateur par son email
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect"));

        // 2. vérifier le mot de passe
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
        }


        // 3. fabriquer le token
        String token = jwtService.generateToken(user);

        // 4. répondre avec le token
        return new LoginResponse(token, user.getId(), user.getRole(), jwtService.getExpiration());
    }
    @org.springframework.transaction.annotation.Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public void changePassword(Long userId, String current, String replacement) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!passwordEncoder.matches(current, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (replacement.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || passwordEncoder.matches(replacement, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        user.setPassword(passwordEncoder.encode(replacement));
    }

    public UserResponse me(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        return new UserResponse(user.getId(), user.getEmail(), user.getRole());
    }
}


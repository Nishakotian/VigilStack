package com.vigilstack.backend.auth;

import com.vigilstack.backend.auth.AuthDtos.LoginRequest;
import com.vigilstack.backend.auth.AuthDtos.RegisterRequest;
import com.vigilstack.backend.model.PortalUser;
import com.vigilstack.backend.repository.PortalUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final PortalUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(PortalUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterRequest input) {
        String email = input.email().trim().toLowerCase(Locale.ROOT);
        String mobile = input.mobileNumber().replaceAll("[^+0-9]", "");
        if (!mobile.matches("\\+?\\d{7,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid mobile number");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (userRepository.existsByMobileNumber(mobile)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this mobile number already exists");
        }

        PortalUser user = new PortalUser();
        user.setName(input.name().trim());
        user.setEmail(email);
        user.setMobileNumber(mobile);
        user.setPasswordHash(passwordEncoder.encode(input.password()));
        user.setRole(input.role());
        userRepository.save(user);
    }

    public PortalPrincipal authenticate(LoginRequest input) {
        PortalUser user = userRepository.findByEmailIgnoreCase(input.email().trim())
                .orElseThrow(this::invalidCredentials);
        if (!user.getName().equalsIgnoreCase(input.name().trim())
                || !user.getRole().equals(input.role())
                || !passwordEncoder.matches(input.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return toPrincipal(user);
    }

    public PortalPrincipal getPrincipal(Long id) {
        return userRepository.findById(id)
                .map(this::toPrincipal)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again"));
    }

    private PortalPrincipal toPrincipal(PortalUser user) {
        return new PortalPrincipal(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Name, email, password or account type is incorrect");
    }
}

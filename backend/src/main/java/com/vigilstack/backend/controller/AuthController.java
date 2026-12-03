package com.vigilstack.backend.controller;

import com.vigilstack.backend.auth.AuthDtos.AuthUser;
import com.vigilstack.backend.auth.AuthDtos.LoginRequest;
import com.vigilstack.backend.auth.AuthDtos.RegisterRequest;
import com.vigilstack.backend.auth.AuthDtos.RegistrationResponse;
import com.vigilstack.backend.auth.AuthService;
import com.vigilstack.backend.auth.PortalPrincipal;
import com.vigilstack.backend.auth.SessionAuth;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class AuthController {

    private final AuthService authService;
    private final SessionAuth sessionAuth;

    public AuthController(AuthService authService, SessionAuth sessionAuth) {
        this.authService = authService;
        this.sessionAuth = sessionAuth;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegisterRequest input) {
        authService.register(input);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RegistrationResponse("Account created. You can now sign in."));
    }

    @PostMapping("/login")
    public AuthUser login(@Valid @RequestBody LoginRequest input, HttpServletRequest request) {
        PortalPrincipal principal = authService.authenticate(input);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(SessionAuth.SESSION_KEY, principal);
        return AuthUser.from(principal);
    }

    @GetMapping("/me")
    public AuthUser me(HttpServletRequest request) {
        PortalPrincipal sessionUser = sessionAuth.requireUser(request.getSession(false));
        PortalPrincipal currentUser = authService.getPrincipal(sessionUser.id());
        request.getSession(false).setAttribute(SessionAuth.SESSION_KEY, currentUser);
        return AuthUser.from(currentUser);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}

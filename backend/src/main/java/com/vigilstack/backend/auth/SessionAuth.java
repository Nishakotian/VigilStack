package com.vigilstack.backend.auth;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SessionAuth {

    public static final String SESSION_KEY = "vigilstackUser";

    public PortalPrincipal requireUser(HttpSession session) {
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        Object principal = session.getAttribute(SESSION_KEY);
        if (principal instanceof PortalPrincipal user) {
            return user;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
    }

    public PortalPrincipal requireRole(HttpSession session, String role) {
        PortalPrincipal user = requireUser(session);
        if (!role.equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This action is not available for your role");
        }
        return user;
    }
}

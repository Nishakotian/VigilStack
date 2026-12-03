package com.vigilstack.backend.controller;

import com.vigilstack.backend.auth.PortalPrincipal;
import com.vigilstack.backend.auth.SessionAuth;
import com.vigilstack.backend.model.AccessRequest;
import com.vigilstack.backend.model.RequestHistory;
import com.vigilstack.backend.service.AccessRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class AccessRequestController {

    private final AccessRequestService service;
    private final SessionAuth sessionAuth;

    public AccessRequestController(AccessRequestService service, SessionAuth sessionAuth) {
        this.service = service;
        this.sessionAuth = sessionAuth;
    }

    @PostMapping
    public AccessRequest createRequest(
            @Valid @RequestBody CreateRequest input,
            HttpServletRequest servletRequest) {
        PortalPrincipal user = sessionAuth.requireRole(servletRequest.getSession(false), "EMPLOYEE");
        AccessRequest request = new AccessRequest();
        request.setSystemName(input.systemName());
        request.setReason(input.reason());
        return service.createRequest(request, user.id(), user.name());
    }

    @GetMapping
    public List<AccessRequest> getAllRequests(HttpServletRequest request) {
        PortalPrincipal user = sessionAuth.requireUser(request.getSession(false));
        return service.getRequestsForUser(user.role(), user.id());
    }

    @GetMapping("/{id}")
    public AccessRequest getRequestById(@PathVariable Long id, HttpServletRequest request) {
        PortalPrincipal user = sessionAuth.requireUser(request.getSession(false));
        AccessRequest accessRequest = service.getRequestById(id);
        if ("EMPLOYEE".equals(user.role()) && !user.id().equals(accessRequest.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view this request");
        }
        return accessRequest;
    }

    @PostMapping("/{id}/approve")
    public AccessRequest approveRequest(@PathVariable Long id, HttpServletRequest request) {
        PortalPrincipal user = sessionAuth.requireRole(request.getSession(false), "MANAGER");
        return service.approveRequest(id, user.name());
    }

    @PostMapping("/{id}/reject")
    public AccessRequest rejectRequest(
            @PathVariable Long id,
            @RequestBody RejectionAction action,
            HttpServletRequest request) {
        PortalPrincipal user = sessionAuth.requireRole(request.getSession(false), "MANAGER");
        return service.rejectRequest(id, user.name(), action.getRejectionReason());
    }

    @GetMapping("/{id}/history")
    public List<RequestHistory> getRequestHistory(@PathVariable Long id, HttpServletRequest request) {
        PortalPrincipal user = sessionAuth.requireUser(request.getSession(false));
        return service.getRequestHistory(id, user.role(), user.id());
    }

    public static class RejectionAction {

        private String rejectionReason;

        public String getRejectionReason() {
            return rejectionReason;
        }

        public void setRejectionReason(String rejectionReason) {
            this.rejectionReason = rejectionReason;
        }
    }

    public record CreateRequest(
            @NotBlank @Pattern(regexp = "GitHub|AWS|Slack|Google Workspace") String systemName,
            @NotBlank @Size(max = 1000) String reason) {
    }
}

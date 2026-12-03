package com.vigilstack.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;

import com.vigilstack.backend.model.AccessRequest;
import com.vigilstack.backend.model.PortalUser;
import com.vigilstack.backend.auth.AuthDtos.LoginRequest;
import com.vigilstack.backend.auth.AuthDtos.RegisterRequest;
import com.vigilstack.backend.auth.AuthDtos.AuthUser;
import com.vigilstack.backend.auth.AuthService;
import com.vigilstack.backend.auth.PortalPrincipal;
import com.vigilstack.backend.auth.SessionAuth;
import com.vigilstack.backend.controller.AccessRequestController;
import com.vigilstack.backend.controller.AuthController;
import com.vigilstack.backend.repository.AccessRequestRepository;
import com.vigilstack.backend.repository.RequestHistoryRepository;
import com.vigilstack.backend.repository.PortalUserRepository;
import com.vigilstack.backend.service.AccessRequestService;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:vigilstack-test;DB_CLOSE_DELAY=-1")
class BackendApplicationTests {

    @Autowired
    private AccessRequestService service;

    @Autowired
    private AccessRequestRepository requestRepository;

    @Autowired
    private RequestHistoryRepository historyRepository;

    @Autowired
    private PortalUserRepository userRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private AuthController authController;

    @Autowired
    private AccessRequestController accessRequestController;

    @Autowired
    private SessionAuth sessionAuth;

    @BeforeEach
    void clearData() {
        historyRepository.deleteAll();
        requestRepository.deleteAll();
        userRepository.deleteAll();
    }

    @AfterEach
    void cleanData() {
        historyRepository.deleteAll();
        requestRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void createRequestStoresPendingRequestAndCreatedHistory() {
        AccessRequest request = new AccessRequest();
        request.setEmployeeName("Asha Nair");
        request.setSystemName("AWS");
        request.setReason("Deploy the production website");

        AccessRequest saved = service.createRequest(request, 42L, "Asha Nair");

        assertNotNull(saved.getId());
        assertEquals("PENDING", saved.getStatus());
        assertEquals("Asha Nair", saved.getEmployeeName());
        assertEquals(42L, saved.getEmployeeId());
        assertEquals(1, historyRepository.findByRequestIdOrderByActionTimeDesc(saved.getId()).size());
        assertEquals("CREATED",
                historyRepository.findByRequestIdOrderByActionTimeDesc(saved.getId()).get(0).getAction());
    }

    @Test
    void managerCanApprovePendingRequest() {
        AccessRequest request = new AccessRequest();
        request.setEmployeeName("Rohan");
        request.setSystemName("GitHub");
        request.setReason("Review source code");

        AccessRequest saved = service.createRequest(request, 43L, "Rohan");
        AccessRequest approved = service.approveRequest(saved.getId(), "Priya Manager");

        assertEquals("APPROVED", approved.getStatus());
        assertEquals("Priya Manager",
                historyRepository.findByRequestIdOrderByActionTimeDesc(saved.getId()).get(0).getPerformedBy());
    }

    @Test
    void rejectRequiresReasonAndRecordsDecision() {
        AccessRequest request = new AccessRequest();
        request.setEmployeeName("Meera");
        request.setSystemName("Slack");
        request.setReason("Join the operations channel");

        AccessRequest saved = service.createRequest(request, 44L, "Meera");

        assertThrows(ResponseStatusException.class,
                () -> service.rejectRequest(saved.getId(), "Priya Manager", " "));

        AccessRequest rejected = service.rejectRequest(saved.getId(), "Priya Manager", "Not role approved");

        assertEquals("REJECTED", rejected.getStatus());
        assertEquals("Not role approved", rejected.getRejectionReason());
        assertEquals("REJECTED",
                historyRepository.findByRequestIdOrderByActionTimeDesc(saved.getId()).get(0).getAction());
    }

    @Test
    void registrationStoresHashedPasswordAndAllowsLogin() {
        RegisterRequest input = new RegisterRequest(
                "Asha Nair", "asha@example.com", "+1 555 010 1234", "strong-pass-1", "EMPLOYEE");

        authService.register(input);

        PortalUser stored = userRepository.findByEmailIgnoreCase("ASHA@example.com").orElseThrow();
        assertNotEquals("strong-pass-1", stored.getPasswordHash());
        assertTrue(stored.getPasswordHash().startsWith("$2"));
        PortalPrincipal signedIn = authService.authenticate(
                new LoginRequest("Asha Nair", "asha@example.com", "strong-pass-1", "EMPLOYEE"));
        assertEquals(stored.getId(), signedIn.id());
    }

    @Test
    void loginRejectsIncorrectNameOrRole() {
        authService.register(new RegisterRequest(
                "Asha Nair", "asha@example.com", "+1 555 010 1234", "strong-pass-1", "EMPLOYEE"));

        assertThrows(ResponseStatusException.class, () -> authService.authenticate(
                new LoginRequest("Another Name", "asha@example.com", "strong-pass-1", "EMPLOYEE")));
        assertThrows(ResponseStatusException.class, () -> authService.authenticate(
                new LoginRequest("Asha Nair", "asha@example.com", "strong-pass-1", "MANAGER")));
    }

    @Test
    void sessionEnforcesRoleAndRequiresSignIn() {
        assertThrows(ResponseStatusException.class, () -> sessionAuth.requireUser(null));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionAuth.SESSION_KEY,
                new PortalPrincipal(7L, "Employee", "employee@example.com", "EMPLOYEE"));

        assertEquals("EMPLOYEE", sessionAuth.requireUser(session).role());
        assertThrows(ResponseStatusException.class, () -> sessionAuth.requireRole(session, "MANAGER"));
    }

    @Test
    void loginCreatesSessionAndLogoutInvalidatesIt() {
        authService.register(new RegisterRequest(
                "Asha Nair", "asha@example.com", "+1 555 010 1234", "strong-pass-1", "EMPLOYEE"));
        MockHttpServletRequest request = new MockHttpServletRequest();

        AuthUser signedIn = authController.login(
                new LoginRequest("Asha Nair", "asha@example.com", "strong-pass-1", "EMPLOYEE"),
                request);

        assertEquals("asha@example.com", signedIn.email());
        assertEquals(signedIn, authController.me(request));
        authController.logout(request);
        assertThrows(ResponseStatusException.class, () -> authController.me(request));
    }

    @Test
    void employeeRequestUsesSessionIdentityAndCannotApprove() {
        authService.register(new RegisterRequest(
                "Asha Nair", "asha@example.com", "+1 555 010 1234", "strong-pass-1", "EMPLOYEE"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        authController.login(
                new LoginRequest("Asha Nair", "asha@example.com", "strong-pass-1", "EMPLOYEE"),
                request);

        AccessRequest created = accessRequestController.createRequest(
                new AccessRequestController.CreateRequest("AWS", "Deploy the website"),
                request);

        assertEquals("Asha Nair", created.getEmployeeName());
        assertEquals(userRepository.findByEmailIgnoreCase("asha@example.com").orElseThrow().getId(),
                created.getEmployeeId());
        assertThrows(ResponseStatusException.class,
                () -> accessRequestController.approveRequest(created.getId(), request));
    }
}

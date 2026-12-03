
package com.vigilstack.backend.service;

import com.vigilstack.backend.model.AccessRequest;
import com.vigilstack.backend.model.RequestHistory;
import com.vigilstack.backend.repository.AccessRequestRepository;
import com.vigilstack.backend.repository.RequestHistoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AccessRequestService {

    private final AccessRequestRepository requestRepository;
    private final RequestHistoryRepository historyRepository;

    public AccessRequestService(
            AccessRequestRepository requestRepository,
            RequestHistoryRepository historyRepository) {

        this.requestRepository = requestRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional
    public AccessRequest createRequest(AccessRequest request, Long employeeId, String employeeName) {

        request.setEmployeeId(employeeId);
        request.setEmployeeName(employeeName);
        request.setStatus("PENDING");
        request.setRejectionReason(null);
        AccessRequest savedRequest = requestRepository.save(request);

        saveHistory(
                savedRequest.getId(),
                "CREATED",
                savedRequest.getEmployeeName(),
                "Access request submitted"
        );

        return savedRequest;
    }

    public List<AccessRequest> getRequestsForUser(String role, Long userId) {
        if ("MANAGER".equals(role)) {
            return requestRepository.findAllByOrderByCreatedAtDesc();
        }
        return requestRepository.findByEmployeeIdOrderByCreatedAtDesc(userId);
    }

    public AccessRequest getRequestById(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Access request not found"));
    }

    @Transactional
    public AccessRequest approveRequest(Long id, String managerName) {

        AccessRequest request = getRequestById(id);

        if (!"PENDING".equals(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending requests can be approved");
        }

        if (managerName == null || managerName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Manager name is required");
        }

        request.setStatus("APPROVED");
        request.setUpdatedAt(LocalDateTime.now());

        AccessRequest updatedRequest = requestRepository.save(request);

        saveHistory(
                id,
                "APPROVED",
                managerName.trim(),
                "Access request approved"
        );

        return updatedRequest;
    }

    @Transactional
    public AccessRequest rejectRequest(
            Long id, String managerName, String rejectionReason) {

        AccessRequest request = getRequestById(id);

        if (!"PENDING".equals(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending requests can be rejected");
        }

        if (rejectionReason == null || rejectionReason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection reason is required");
        }

        if (managerName == null || managerName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Manager name is required");
        }

        request.setStatus("REJECTED");
        request.setRejectionReason(rejectionReason.trim());
        request.setUpdatedAt(LocalDateTime.now());

        AccessRequest updatedRequest = requestRepository.save(request);

        saveHistory(
                id,
                "REJECTED",
                managerName.trim(),
                rejectionReason.trim()
        );

        return updatedRequest;
    }

    public List<RequestHistory> getRequestHistory(Long requestId, String role, Long userId) {
        AccessRequest request = getRequestById(requestId);
        if (!"MANAGER".equals(role) && !userId.equals(request.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view this request's history");
        }

        return historyRepository
                .findByRequestIdOrderByActionTimeDesc(requestId);
    }

    private void saveHistory(
            Long requestId,
            String action,
            String performedBy,
            String details) {

        RequestHistory history = new RequestHistory();

        history.setRequestId(requestId);
        history.setAction(action);
        history.setPerformedBy(performedBy);
        history.setDetails(details);

        historyRepository.save(history);
    }
}

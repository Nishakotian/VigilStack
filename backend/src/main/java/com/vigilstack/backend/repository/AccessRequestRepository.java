
package com.vigilstack.backend.repository;

import com.vigilstack.backend.model.AccessRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccessRequestRepository
        extends JpaRepository<AccessRequest, Long> {

    List<AccessRequest> findAllByOrderByCreatedAtDesc();

    List<AccessRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
}

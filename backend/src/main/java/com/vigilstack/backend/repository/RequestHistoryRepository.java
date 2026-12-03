
package com.vigilstack.backend.repository;

import com.vigilstack.backend.model.RequestHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RequestHistoryRepository
        extends JpaRepository<RequestHistory, Long> {

    List<RequestHistory> findByRequestIdOrderByActionTimeDesc(Long requestId);
}

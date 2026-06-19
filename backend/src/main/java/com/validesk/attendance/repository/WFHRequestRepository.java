package com.validesk.attendance.repository;

import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.model.WFHRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WFHRequestRepository extends JpaRepository<WFHRequest, Long> {
    @EntityGraph(attributePaths = "employee")
    List<WFHRequest> findByEmployeeIdOrderByDateDesc(Long employeeId);

    @EntityGraph(attributePaths = "employee")
    List<WFHRequest> findByEmployeeManagerIdOrderByDateDesc(Long managerId);

    @EntityGraph(attributePaths = "employee")
    List<WFHRequest> findByEmployeeManagerIdAndStatusOrderByDateAsc(Long managerId, RequestStatus status);

    @EntityGraph(attributePaths = "employee")
    List<WFHRequest> findByGroupId(UUID groupId);

    Optional<WFHRequest> findByEmployeeIdAndDateAndStatus(Long employeeId, LocalDate date, RequestStatus status);
}

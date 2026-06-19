package com.validesk.attendance.repository;

import com.validesk.attendance.model.LeaveRequest;
import com.validesk.attendance.model.RequestStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByEmployeeIdOrderByDateDesc(Long employeeId);

    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByEmployeeManagerIdOrderByDateDesc(Long managerId);

    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByEmployeeManagerIdAndStatusOrderByDateAsc(Long managerId, RequestStatus status);

    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findByGroupId(UUID groupId);
}

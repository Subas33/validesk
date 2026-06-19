package com.validesk.attendance.controller;

import com.validesk.attendance.dto.RequestDtos.DecisionRequest;
import com.validesk.attendance.dto.RequestDtos.LeaveCreateRequest;
import com.validesk.attendance.dto.RequestDtos.LeaveResponse;
import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.LeaveRequestService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/leave-requests")
public class LeaveRequestController {
    private final LeaveRequestService leaveRequests;
    private final CurrentUserService currentUser;

    public LeaveRequestController(LeaveRequestService leaveRequests, CurrentUserService currentUser) {
        this.leaveRequests = leaveRequests;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<LeaveResponse> list() {
        return leaveRequests.list(currentUser.get()).stream().map(LeaveResponse::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    public List<LeaveResponse> create(@Valid @RequestBody LeaveCreateRequest request) {
        return leaveRequests.create(currentUser.get(), request.startDate(), request.endDate(), request.leaveType(), request.comment())
                .stream().map(LeaveResponse::from).toList();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse approve(@PathVariable Long id, @RequestBody(required = false) DecisionRequest ignored) {
        return LeaveResponse.from(leaveRequests.decide(currentUser.get(), id, RequestStatus.APPROVED));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse reject(@PathVariable Long id, @RequestBody(required = false) DecisionRequest ignored) {
        return LeaveResponse.from(leaveRequests.decide(currentUser.get(), id, RequestStatus.REJECTED));
    }
}

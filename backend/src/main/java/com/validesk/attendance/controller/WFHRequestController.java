package com.validesk.attendance.controller;

import com.validesk.attendance.dto.RequestDtos.DecisionRequest;
import com.validesk.attendance.dto.RequestDtos.WfhCreateRequest;
import com.validesk.attendance.dto.RequestDtos.WfhResponse;
import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.WFHRequestService;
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
@RequestMapping("/wfh-requests")
public class WFHRequestController {
    private final WFHRequestService wfhRequests;
    private final CurrentUserService currentUser;

    public WFHRequestController(WFHRequestService wfhRequests, CurrentUserService currentUser) {
        this.wfhRequests = wfhRequests;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<WfhResponse> list() {
        return wfhRequests.list(currentUser.get()).stream().map(WfhResponse::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('EMPLOYEE')")
    public List<WfhResponse> create(@Valid @RequestBody WfhCreateRequest request) {
        return wfhRequests.create(currentUser.get(), request.startDate(), request.endDate(), request.reason())
                .stream().map(WfhResponse::from).toList();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public WfhResponse approve(@PathVariable Long id, @RequestBody(required = false) DecisionRequest ignored) {
        return WfhResponse.from(wfhRequests.decide(currentUser.get(), id, RequestStatus.APPROVED));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public WfhResponse reject(@PathVariable Long id, @RequestBody(required = false) DecisionRequest ignored) {
        return WfhResponse.from(wfhRequests.decide(currentUser.get(), id, RequestStatus.REJECTED));
    }
}

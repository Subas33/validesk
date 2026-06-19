package com.validesk.attendance.controller;

import com.validesk.attendance.dto.PeriodDtos.FinalizePeriodRequest;
import com.validesk.attendance.dto.PeriodDtos.PeriodDto;
import com.validesk.attendance.repository.AttendancePeriodRepository;
import com.validesk.attendance.service.AttendancePolicyService;
import com.validesk.attendance.service.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/periods")
public class PeriodController {
    private final AttendancePeriodRepository periods;
    private final AttendancePolicyService policy;
    private final CurrentUserService currentUser;

    public PeriodController(AttendancePeriodRepository periods, AttendancePolicyService policy, CurrentUserService currentUser) {
        this.periods = periods;
        this.policy = policy;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public List<PeriodDto> list() {
        return periods.findByManagerIdOrderByStartDateDesc(currentUser.get().getId()).stream().map(PeriodDto::from).toList();
    }

    @PostMapping("/finalize")
    @PreAuthorize("hasRole('MANAGER')")
    public PeriodDto finalizePeriod(@Valid @RequestBody FinalizePeriodRequest request) {
        return PeriodDto.from(policy.finalizePeriod(currentUser.get(), request.label(), request.startDate(), request.endDate()));
    }
}

package com.validesk.attendance.controller;

import com.validesk.attendance.dto.ValidationDtos.MismatchDto;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.ValidationService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mismatches")
@PreAuthorize("hasRole('MANAGER')")
public class MismatchController {
    private final MismatchRepository mismatches;
    private final CurrentUserService currentUser;
    private final ValidationService validationService;

    public MismatchController(MismatchRepository mismatches, CurrentUserService currentUser, ValidationService validationService) {
        this.mismatches = mismatches;
        this.currentUser = currentUser;
        this.validationService = validationService;
    }

    @GetMapping
    public List<MismatchDto> active() {
        return mismatches.findByEmployeeManagerIdAndActiveTrueOrderByEmployeeNameAscDateAsc(currentUser.get().getId())
                .stream().map(MismatchDto::from).toList();
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        validationService.deleteMismatch(currentUser.get(), id);
    }
}

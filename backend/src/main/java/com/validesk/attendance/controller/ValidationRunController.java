package com.validesk.attendance.controller;

import com.validesk.attendance.dto.ValidationDtos.ConfirmHolidaysRequest;
import com.validesk.attendance.dto.ValidationDtos.ValidationRunDto;
import com.validesk.attendance.model.ValidationRun;
import com.validesk.attendance.repository.ConfirmedHolidayRepository;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.repository.ValidationRunRepository;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.ValidationService;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/validation-runs")
@PreAuthorize("hasRole('MANAGER')")
public class ValidationRunController {
    private final ValidationService validationService;
    private final ValidationRunRepository runs;
    private final ConfirmedHolidayRepository holidays;
    private final MismatchRepository mismatches;
    private final CurrentUserService currentUser;

    public ValidationRunController(ValidationService validationService, ValidationRunRepository runs,
                                   ConfirmedHolidayRepository holidays, MismatchRepository mismatches,
                                   CurrentUserService currentUser) {
        this.validationService = validationService;
        this.runs = runs;
        this.holidays = holidays;
        this.mismatches = mismatches;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ValidationRunDto> list() {
        return runs.findByManagerIdOrderByCreatedAtDesc(currentUser.get().getId()).stream()
                .map(run -> ValidationRunDto.from(run, holidays.findByValidationRunIdOrderByDate(run.getId()),
                        mismatches.findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(run.getId())))
                .toList();
    }

    @PostMapping("/upload")
    public ValidationRunDto upload(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(name = "employeeIds", required = false) List<Long> employeeIds,
            @RequestParam(name = "periodLabel", required = false) String periodLabel
    ) {
        ValidationRun run = validationService.uploadAndPrepare(currentUser.get(), files, employeeIds, periodLabel);
        return details(run);
    }

    @GetMapping("/{id}")
    public ValidationRunDto get(@PathVariable Long id) {
        ValidationRun run = validationService.runForManager(currentUser.get(), id);
        return details(run);
    }

    @PostMapping("/{id}/confirm-holidays")
    public ValidationRunDto confirmHolidays(@PathVariable Long id, @RequestBody ConfirmHolidaysRequest request) {
        ValidationRun run = validationService.confirmHolidaysAndCompare(currentUser.get(), id,
                new HashSet<>(request.dates() == null ? List.<LocalDate>of() : request.dates()));
        return details(run);
    }

    private ValidationRunDto details(ValidationRun run) {
        return ValidationRunDto.from(run, holidays.findByValidationRunIdOrderByDate(run.getId()),
                mismatches.findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(run.getId()));
    }
}

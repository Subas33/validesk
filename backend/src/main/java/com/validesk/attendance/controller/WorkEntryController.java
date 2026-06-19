package com.validesk.attendance.controller;

import com.validesk.attendance.dto.WorkEntryDto;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.WorkEntryService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/work-entries")
public class WorkEntryController {
    private final WorkEntryService workEntries;
    private final CurrentUserService currentUser;

    public WorkEntryController(WorkEntryService workEntries, CurrentUserService currentUser) {
        this.workEntries = workEntries;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<WorkEntryDto> list(
            @RequestParam(required = false) Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end
    ) {
        return workEntries.list(currentUser.get(), employeeId, start, end).stream().map(WorkEntryDto::from).toList();
    }

    @PatchMapping("/{id}")
    public WorkEntryDto update(@PathVariable Long id, @RequestBody UpdateWorkEntryRequest request) {
        return WorkEntryDto.from(workEntries.update(currentUser.get(), id, request.type(), request.location(), request.reasonCode()));
    }

    public record UpdateWorkEntryRequest(WorkType type, WorkLocation location, String reasonCode) {
    }
}

package com.validesk.attendance.dto;

import com.validesk.attendance.model.EntryStatus;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import java.time.Instant;
import java.time.LocalDate;

public record WorkEntryDto(
        Long id,
        Long employeeId,
        String employeeName,
        LocalDate date,
        int hoursWorked,
        WorkType type,
        WorkLocation location,
        EntryStatus status,
        String source,
        String reasonCode,
        Instant lockedAt
) {
    public static WorkEntryDto from(WorkEntry entry) {
        return new WorkEntryDto(
                entry.getId(),
                entry.getEmployee().getId(),
                entry.getEmployee().getName(),
                entry.getDate(),
                entry.getHoursWorked(),
                entry.getType(),
                entry.getLocation(),
                entry.getStatus(),
                entry.getSource(),
                entry.getReasonCode(),
                entry.getLockedAt()
        );
    }
}

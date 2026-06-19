package com.validesk.attendance.dto;

import com.validesk.attendance.model.ConfirmedHoliday;
import com.validesk.attendance.model.Mismatch;
import com.validesk.attendance.model.MismatchField;
import com.validesk.attendance.model.ValidationRun;
import com.validesk.attendance.model.ValidationRunStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ValidationDtos {
    private ValidationDtos() {
    }

    public record ValidationRunDto(Long id, String periodLabel, ValidationRunStatus status, Instant createdAt,
                                   Instant completedAt, String warnings, List<HolidayDto> holidays, List<MismatchDto> mismatches) {
        public static ValidationRunDto from(ValidationRun run, List<ConfirmedHoliday> holidays, List<Mismatch> mismatches) {
            return new ValidationRunDto(
                    run.getId(),
                    run.getPeriodLabel(),
                    run.getStatus(),
                    run.getCreatedAt(),
                    run.getCompletedAt(),
                    run.getWarnings(),
                    holidays.stream().map(HolidayDto::from).toList(),
                    mismatches.stream().map(MismatchDto::from).toList()
            );
        }
    }

    public record HolidayDto(Long id, LocalDate date, boolean confirmed) {
        public static HolidayDto from(ConfirmedHoliday holiday) {
            return new HolidayDto(holiday.getId(), holiday.getDate(), holiday.isConfirmed());
        }
    }

    public record ConfirmHolidaysRequest(List<LocalDate> dates) {
    }

    public record MismatchDto(Long id, Long employeeId, String employeeName, LocalDate date, MismatchField field,
                              String excelValue, String systemValue, boolean active) {
        public static MismatchDto from(Mismatch mismatch) {
            return new MismatchDto(
                    mismatch.getId(),
                    mismatch.getEmployee().getId(),
                    mismatch.getEmployee().getName(),
                    mismatch.getDate(),
                    mismatch.getField(),
                    mismatch.getExcelValue(),
                    mismatch.getSystemValue(),
                    mismatch.isActive()
            );
        }
    }
}

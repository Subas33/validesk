package com.validesk.attendance.dto;

import com.validesk.attendance.model.AttendancePeriod;
import com.validesk.attendance.model.PeriodStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

public final class PeriodDtos {
    private PeriodDtos() {
    }

    public record PeriodDto(Long id, String label, LocalDate startDate, LocalDate endDate, PeriodStatus status, Instant finalizedAt) {
        public static PeriodDto from(AttendancePeriod period) {
            return new PeriodDto(period.getId(), period.getLabel(), period.getStartDate(), period.getEndDate(), period.getStatus(), period.getFinalizedAt());
        }
    }

    public record FinalizePeriodRequest(@NotBlank String label, @NotNull LocalDate startDate, @NotNull LocalDate endDate) {
    }
}

package com.validesk.attendance.dto;

import com.validesk.attendance.model.LeaveRequest;
import com.validesk.attendance.model.LeaveType;
import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.model.WFHRequest;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class RequestDtos {
    private RequestDtos() {
    }

    public record LeaveCreateRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate, @NotNull LeaveType leaveType, String comment) {
    }

    public record WfhCreateRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate, String reason) {
    }

    public record DecisionRequest(String comment) {
    }

    public record LeaveResponse(Long id, UUID groupId, Long employeeId, String employeeName, LocalDate date, LeaveType leaveType,
                                String comment, RequestStatus status, Instant createdAt, Instant decidedAt) {
        public static LeaveResponse from(LeaveRequest request) {
            return new LeaveResponse(
                    request.getId(),
                    request.getGroupId(),
                    request.getEmployee().getId(),
                    request.getEmployee().getName(),
                    request.getDate(),
                    request.getLeaveType(),
                    request.getComment(),
                    request.getStatus(),
                    request.getCreatedAt(),
                    request.getDecidedAt()
            );
        }
    }

    public record WfhResponse(Long id, UUID groupId, Long employeeId, String employeeName, LocalDate date, String reason,
                              RequestStatus status, Instant createdAt, Instant decidedAt) {
        public static WfhResponse from(WFHRequest request) {
            return new WfhResponse(
                    request.getId(),
                    request.getGroupId(),
                    request.getEmployee().getId(),
                    request.getEmployee().getName(),
                    request.getDate(),
                    request.getReason(),
                    request.getStatus(),
                    request.getCreatedAt(),
                    request.getDecidedAt()
            );
        }
    }
}

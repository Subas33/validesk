package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.LeaveRequest;
import com.validesk.attendance.model.LeaveType;
import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.LeaveRequestRepository;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaveRequestService {
    private final LeaveRequestRepository requests;
    private final UserRepository users;
    private final WorkEntryRepository entries;
    private final AttendancePolicyService policy;
    private final NotificationService notifications;

    public LeaveRequestService(LeaveRequestRepository requests, UserRepository users, WorkEntryRepository entries,
                               AttendancePolicyService policy, NotificationService notifications) {
        this.requests = requests;
        this.users = users;
        this.entries = entries;
        this.policy = policy;
        this.notifications = notifications;
    }

    @Transactional
    public List<LeaveRequest> create(AppUser employee, LocalDate start, LocalDate end, LeaveType type, String comment) {
        if (employee.getRole() != Role.EMPLOYEE) {
            throw ApiException.forbidden("Only employees can create leave requests");
        }
        if (end.isBefore(start)) {
            throw ApiException.badRequest("endDate must be on or after startDate");
        }
        UUID groupId = UUID.randomUUID();
        List<LeaveRequest> created = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            LeaveRequest request = new LeaveRequest();
            request.setGroupId(groupId);
            request.setEmployee(employee);
            request.setDate(date);
            request.setLeaveType(type);
            request.setComment(comment);
            created.add(request);
        }
        List<LeaveRequest> saved = requests.saveAll(created);
        notifications.notify(employee.getManager(), "LEAVE_PENDING", employee.getName() + " submitted leave request", "/manager/requests");
        return saved;
    }

    public List<LeaveRequest> list(AppUser actor) {
        if (actor.getRole() == Role.MANAGER) {
            return requests.findByEmployeeManagerIdOrderByDateDesc(actor.getId());
        }
        return requests.findByEmployeeIdOrderByDateDesc(actor.getId());
    }

    @Transactional
    public LeaveRequest decide(AppUser manager, Long id, RequestStatus status) {
        if (manager.getRole() != Role.MANAGER) {
            throw ApiException.forbidden("Only managers can approve or reject leave requests");
        }
        LeaveRequest request = requests.findById(id).orElseThrow(() -> ApiException.notFound("Leave request not found"));
        if (request.getEmployee().getManager() == null || !request.getEmployee().getManager().getId().equals(manager.getId())) {
            throw ApiException.forbidden("Request is not for this manager's team");
        }
        if (request.getStatus() != RequestStatus.PENDING) {
            throw ApiException.badRequest("Request is already decided");
        }
        request.setStatus(status);
        request.setDecidedBy(manager);
        request.setDecidedAt(Instant.now());
        if (status == RequestStatus.APPROVED) {
            applyApprovedLeave(request);
        }
        notifications.notify(request.getEmployee(), "LEAVE_" + status.name(), "Leave request for " + request.getDate() + " was " + status.name().toLowerCase(), "/employee/requests");
        return requests.save(request);
    }

    private void applyApprovedLeave(LeaveRequest request) {
        AppUser employee = request.getEmployee();
        WorkEntry entry = entries.findByEmployeeIdAndDate(employee.getId(), request.getDate())
                .orElseGet(() -> policy.defaultEntry(employee, request.getDate()));
        policy.assertEditable(entry);
        entry.setEmployee(employee);
        entry.setDate(request.getDate());
        entry.setType(WorkType.LEAVE);
        entry.setHoursWorked(0);
        entry.setSource("LEAVE_REQUEST");
        entry.setReasonCode(request.getLeaveType().name());
        entries.save(entry);
    }
}

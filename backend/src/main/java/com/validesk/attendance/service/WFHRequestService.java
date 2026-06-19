package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.RequestStatus;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.WFHRequest;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.WFHRequestRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WFHRequestService {
    private final WFHRequestRepository requests;
    private final WorkEntryRepository entries;
    private final AttendancePolicyService policy;
    private final NotificationService notifications;

    public WFHRequestService(WFHRequestRepository requests, WorkEntryRepository entries, AttendancePolicyService policy,
                             NotificationService notifications) {
        this.requests = requests;
        this.entries = entries;
        this.policy = policy;
        this.notifications = notifications;
    }

    @Transactional
    public List<WFHRequest> create(AppUser employee, LocalDate start, LocalDate end, String reason) {
        if (employee.getRole() != Role.EMPLOYEE) {
            throw ApiException.forbidden("Only employees can create WFH requests");
        }
        if (end.isBefore(start)) {
            throw ApiException.badRequest("endDate must be on or after startDate");
        }
        UUID groupId = UUID.randomUUID();
        List<WFHRequest> created = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            WFHRequest request = new WFHRequest();
            request.setGroupId(groupId);
            request.setEmployee(employee);
            request.setDate(date);
            request.setReason(reason);
            created.add(request);
        }
        List<WFHRequest> saved = requests.saveAll(created);
        notifications.notify(employee.getManager(), "WFH_PENDING", employee.getName() + " submitted WFH request", "/manager/requests");
        return saved;
    }

    public List<WFHRequest> list(AppUser actor) {
        if (actor.getRole() == Role.MANAGER) {
            return requests.findByEmployeeManagerIdOrderByDateDesc(actor.getId());
        }
        return requests.findByEmployeeIdOrderByDateDesc(actor.getId());
    }

    @Transactional
    public WFHRequest decide(AppUser manager, Long id, RequestStatus status) {
        if (manager.getRole() != Role.MANAGER) {
            throw ApiException.forbidden("Only managers can approve or reject WFH requests");
        }
        WFHRequest request = requests.findById(id).orElseThrow(() -> ApiException.notFound("WFH request not found"));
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
            applyApprovedWfh(request);
        }
        notifications.notify(request.getEmployee(), "WFH_" + status.name(), "WFH request for " + request.getDate() + " was " + status.name().toLowerCase(), "/employee/requests");
        return requests.save(request);
    }

    private void applyApprovedWfh(WFHRequest request) {
        AppUser employee = request.getEmployee();
        WorkEntry entry = entries.findByEmployeeIdAndDate(employee.getId(), request.getDate())
                .orElseGet(() -> policy.defaultEntry(employee, request.getDate()));
        policy.assertEditable(entry);
        if (entry.getType() == WorkType.WORK) {
            entry.setLocation(WorkLocation.WFH);
            entry.setSource("WFH_REQUEST");
            entry.setReasonCode("WFH");
            entries.save(entry);
        }
    }
}

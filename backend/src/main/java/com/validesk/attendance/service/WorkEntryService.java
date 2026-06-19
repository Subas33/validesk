package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.WFHRequestRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import com.validesk.attendance.model.RequestStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkEntryService {
    private final WorkEntryRepository entries;
    private final UserRepository users;
    private final AttendancePolicyService policy;
    private final WFHRequestRepository wfhRequests;

    public WorkEntryService(WorkEntryRepository entries, UserRepository users, AttendancePolicyService policy, WFHRequestRepository wfhRequests) {
        this.entries = entries;
        this.users = users;
        this.policy = policy;
        this.wfhRequests = wfhRequests;
    }

    @Transactional
    public List<WorkEntry> list(AppUser actor, Long employeeId, LocalDate start, LocalDate end) {
        AppUser employee = resolveEmployee(actor, employeeId);
        policy.ensureEntries(employee, start, end, null);
        return entries.findByEmployeeIdAndDateBetweenOrderByDate(employee.getId(), start, end);
    }

    @Transactional
    public WorkEntry update(AppUser actor, Long id, WorkType type, WorkLocation location, String reasonCode) {
        WorkEntry entry = entries.findById(id).orElseThrow(() -> ApiException.notFound("Work entry not found"));
        assertCanAccess(actor, entry.getEmployee());
        policy.assertEditable(entry);
        if (type != null) {
            entry.setType(type);
            entry.setHoursWorked(type == WorkType.WORK ? 8 : 0);
        }
        if (location != null) {
            if (location == WorkLocation.WFH && !isDefaultWfh(entry.getDate())
                    && wfhRequests.findByEmployeeIdAndDateAndStatus(entry.getEmployee().getId(), entry.getDate(), RequestStatus.APPROVED).isEmpty()) {
                throw ApiException.badRequest("WFH on this date requires an approved WFH request");
            }
            entry.setLocation(location);
        }
        if (reasonCode != null) {
            entry.setReasonCode(reasonCode);
        }
        entry.setSource("MANUAL");
        return entries.save(entry);
    }

    private boolean isDefaultWfh(LocalDate date) {
        return !policy.isWeekend(date) && policy.defaultLocation(date) == WorkLocation.WFH;
    }

    private AppUser resolveEmployee(AppUser actor, Long employeeId) {
        if (actor.getRole() == Role.EMPLOYEE) {
            return actor;
        }
        if (employeeId == null) {
            throw ApiException.badRequest("employeeId is required for manager attendance lookup");
        }
        AppUser employee = users.findById(employeeId).orElseThrow(() -> ApiException.notFound("Employee not found"));
        assertCanAccess(actor, employee);
        return employee;
    }

    private void assertCanAccess(AppUser actor, AppUser employee) {
        if (actor.getRole() == Role.EMPLOYEE && !actor.getId().equals(employee.getId())) {
            throw ApiException.forbidden("Employees can only access their own attendance");
        }
        if (actor.getRole() == Role.MANAGER && (employee.getManager() == null || !actor.getId().equals(employee.getManager().getId()))) {
            throw ApiException.forbidden("Employee is not in this manager's team");
        }
    }
}

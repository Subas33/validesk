package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.AttendancePeriod;
import com.validesk.attendance.model.EntryStatus;
import com.validesk.attendance.model.PeriodStatus;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.AttendancePeriodRepository;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendancePolicyService {
    private final WorkEntryRepository entries;
    private final AttendancePeriodRepository periods;
    private final UserRepository users;

    public AttendancePolicyService(WorkEntryRepository entries, AttendancePeriodRepository periods, UserRepository users) {
        this.entries = entries;
        this.periods = periods;
        this.users = users;
    }

    @Transactional
    public List<WorkEntry> ensureEntries(AppUser employee, LocalDate start, LocalDate end, AttendancePeriod period) {
        if (employee.getRole() != Role.EMPLOYEE) {
            throw ApiException.badRequest("Attendance can only be generated for employees");
        }
        List<WorkEntry> created = new ArrayList<>();
        Map<LocalDate, WorkEntry> existingByDate = new HashMap<>();
        for (WorkEntry entry : entries.findByEmployeeIdAndDateBetweenOrderByDate(employee.getId(), start, end)) {
            existingByDate.put(entry.getDate(), entry);
        }
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            WorkEntry entry = existingByDate.get(date);
            if (entry == null) {
                WorkEntry generated = defaultEntry(employee, date);
                generated.setPeriod(period);
                try {
                    WorkEntry saved = entries.saveAndFlush(generated);
                    existingByDate.put(date, saved);
                    created.add(saved);
                    continue;
                } catch (DataIntegrityViolationException ex) {
                    entry = entries.findByEmployeeIdAndDate(employee.getId(), date).orElseThrow(() -> ex);
                    existingByDate.put(date, entry);
                }
            }
            if (entry.getId() == null) {
                WorkEntry saved = entries.save(entry);
                existingByDate.put(date, saved);
                created.add(saved);
            } else if (entry.getPeriod() == null && period != null) {
                entry.setPeriod(period);
                entries.save(entry);
            }
        }
        return created;
    }

    public WorkEntry defaultEntry(AppUser employee, LocalDate date) {
        WorkEntry entry = new WorkEntry();
        entry.setEmployee(employee);
        entry.setDate(date);
        if (isWeekend(date)) {
            entry.setType(WorkType.LEAVE);
            entry.setHoursWorked(0);
            entry.setLocation(WorkLocation.OFFICE);
            entry.setReasonCode("WH");
        } else {
            entry.setType(WorkType.WORK);
            entry.setHoursWorked(8);
            entry.setLocation(defaultLocation(date));
        }
        entry.setStatus(EntryStatus.DRAFT);
        entry.setSource("POLICY");
        return entry;
    }

    public boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public WorkLocation defaultLocation(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        if (day == DayOfWeek.MONDAY || day == DayOfWeek.THURSDAY || day == DayOfWeek.FRIDAY) {
            return WorkLocation.OFFICE;
        }
        return WorkLocation.WFH;
    }

    @Transactional
    public AttendancePeriod getOrCreatePeriod(AppUser manager, String label, LocalDate start, LocalDate end) {
        if (manager.getRole() != Role.MANAGER) {
            throw ApiException.forbidden("Only managers can own attendance periods");
        }
        return periods.findByManagerIdAndLabel(manager.getId(), label).orElseGet(() -> {
            AttendancePeriod period = new AttendancePeriod();
            period.setManager(manager);
            period.setLabel(label);
            period.setStartDate(start);
            period.setEndDate(end);
            return periods.save(period);
        });
    }

    @Transactional
    public AttendancePeriod finalizePeriod(AppUser manager, String label, LocalDate start, LocalDate end) {
        AttendancePeriod period = getOrCreatePeriod(manager, label, start, end);
        List<AppUser> employees = users.findByManagerIdOrderByName(manager.getId());
        for (AppUser employee : employees) {
            ensureEntries(employee, start, end, period);
        }
        List<WorkEntry> periodEntries = entries.findByEmployeeManagerIdAndDateBetweenOrderByEmployeeNameAscDateAsc(manager.getId(), start, end);
        Instant now = Instant.now();
        for (WorkEntry entry : periodEntries) {
            entry.setStatus(EntryStatus.APPROVED);
            entry.setLockedAt(now);
            entry.setPeriod(period);
        }
        entries.saveAll(periodEntries);
        period.setStatus(PeriodStatus.FINALIZED);
        period.setFinalizedAt(now);
        return periods.save(period);
    }

    public void assertEditable(WorkEntry entry) {
        if (entry.getLockedAt() != null || entry.getStatus() == EntryStatus.APPROVED) {
            throw ApiException.badRequest("Approved attendance entries are locked");
        }
    }
}

package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AttendancePolicyServiceTest {
    @Test
    void defaultsWeekdaysWeekendsAndLocationPolicy() {
        AttendancePolicyService policy = new AttendancePolicyService(null, null, null);
        AppUser employee = new AppUser();
        employee.setRole(Role.EMPLOYEE);

        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 1)).getType()).isEqualTo(WorkType.WORK);
        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 1)).getLocation()).isEqualTo(WorkLocation.OFFICE);
        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 2)).getLocation()).isEqualTo(WorkLocation.WFH);
        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 4)).getLocation()).isEqualTo(WorkLocation.OFFICE);
        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 6)).getType()).isEqualTo(WorkType.LEAVE);
        assertThat(policy.defaultEntry(employee, LocalDate.of(2026, 6, 6)).getHoursWorked()).isZero();
    }
}

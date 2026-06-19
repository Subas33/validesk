package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:attendance-policy;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "validesk.upload-dir=${java.io.tmpdir}/validesk-test-uploads"
})
class AttendancePolicyConcurrencyTest {
    @Autowired
    AttendancePolicyService policy;
    @Autowired
    UserRepository users;
    @Autowired
    WorkEntryRepository entries;

    @Test
    void ensureEntriesIsIdempotentForExistingDates() {
        AppUser manager = user("Policy Manager", "policy-manager@test.com", Role.MANAGER, null);
        AppUser employee = user("Policy Employee", "policy-employee@test.com", Role.EMPLOYEE, manager);
        LocalDate start = LocalDate.of(2026, 5, 26);
        LocalDate end = LocalDate.of(2026, 5, 28);

        policy.ensureEntries(employee, start, end, null);
        policy.ensureEntries(employee, start, end, null);

        assertThat(entries.findByEmployeeIdAndDateBetweenOrderByDate(employee.getId(), start, end)).hasSize(3);
    }

    private AppUser user(String name, String email, Role role, AppUser manager) {
        AppUser user = new AppUser();
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setPasswordHash("hash");
        user.setManager(manager);
        return users.save(user);
    }
}

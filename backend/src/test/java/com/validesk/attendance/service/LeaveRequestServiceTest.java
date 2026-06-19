package com.validesk.attendance.service;

import com.validesk.attendance.dto.RequestDtos.LeaveResponse;
import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.LeaveType;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:leave-list;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "validesk.upload-dir=${java.io.tmpdir}/validesk-test-uploads"
})
class LeaveRequestServiceTest {
    @Autowired
    LeaveRequestService leaveRequests;
    @Autowired
    UserRepository users;

    @Test
    void listResultsCanBeMappedAfterServiceReturns() {
        AppUser manager = user("List Manager", "list-manager@test.com", Role.MANAGER, null);
        AppUser employee = user("List Employee", "list-employee@test.com", Role.EMPLOYEE, manager);

        leaveRequests.create(employee, LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 11), LeaveType.CASUAL, "Family event");

        List<LeaveResponse> responses = leaveRequests.list(employee).stream().map(LeaveResponse::from).toList();

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(LeaveResponse::employeeName).containsOnly("List Employee");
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

package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.ValidationRun;
import com.validesk.attendance.model.ValidationRunStatus;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkLocation;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:validation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "validesk.upload-dir=${java.io.tmpdir}/validesk-test-uploads"
})
class ValidationServiceTest {
    @Autowired
    ValidationService validationService;
    @Autowired
    UserRepository users;
    @Autowired
    WorkEntryRepository entries;
    @Autowired
    MismatchRepository mismatches;

    @Test
    void validationCreatesTypeAndHoursMismatchesWithoutLocationComparison() throws Exception {
        AppUser manager = user("Manager", "manager@test.com", Role.MANAGER, null);
        AppUser employee = user("Employee", "employee@test.com", Role.EMPLOYEE, manager);
        WorkEntry systemLeave = new WorkEntry();
        systemLeave.setEmployee(employee);
        systemLeave.setDate(LocalDate.of(2026, 6, 1));
        systemLeave.setType(WorkType.LEAVE);
        systemLeave.setHoursWorked(0);
        systemLeave.setLocation(WorkLocation.WFH);
        systemLeave.setSource("TEST");
        entries.save(systemLeave);

        MockMultipartFile file = new MockMultipartFile("files", "employee.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", workbookBytes());

        ValidationRun run = validationService.uploadAndPrepare(manager, List.of(file), List.of(employee.getId()), "JUNE2026");

        assertThat(run.getStatus()).isEqualTo(ValidationRunStatus.COMPLETED);
        assertThat(mismatches.findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(run.getId()))
                .extracting("field")
                .hasSize(2);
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

    private byte[] workbookBytes() throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("JUNE2026");
            Row dateRow = sheet.createRow(11);
            Row dayRow = sheet.createRow(12);
            Row valueRow = sheet.createRow(13);
            dateRow.createCell(2).setCellValue("Date");
            dayRow.createCell(2).setCellValue("Day");
            dateRow.createCell(3).setCellValue(java.sql.Date.valueOf(LocalDate.of(2026, 6, 1)));
            dayRow.createCell(3).setCellValue("Monday");
            workbook.write(output);
            return output.toByteArray();
        }
    }
}

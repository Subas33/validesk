package com.validesk.attendance.service;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.AttendancePeriod;
import com.validesk.attendance.model.ConfirmedHoliday;
import com.validesk.attendance.model.ExcelUpload;
import com.validesk.attendance.model.Mismatch;
import com.validesk.attendance.model.MismatchField;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.model.ValidationRun;
import com.validesk.attendance.model.ValidationRunStatus;
import com.validesk.attendance.model.WorkEntry;
import com.validesk.attendance.model.WorkType;
import com.validesk.attendance.repository.ConfirmedHolidayRepository;
import com.validesk.attendance.repository.ExcelUploadRepository;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.repository.ValidationRunRepository;
import com.validesk.attendance.repository.WorkEntryRepository;
import com.validesk.attendance.service.ExcelParserService.ParsedDay;
import com.validesk.attendance.service.ExcelParserService.ParsedTimesheet;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ValidationService {
    private final ValidationRunRepository runs;
    private final ExcelUploadRepository uploads;
    private final ConfirmedHolidayRepository holidays;
    private final MismatchRepository mismatches;
    private final UserRepository users;
    private final WorkEntryRepository entries;
    private final ExcelParserService parser;
    private final AttendancePolicyService policy;
    private final NotificationService notifications;
    private final Path uploadDir;

    public ValidationService(ValidationRunRepository runs, ExcelUploadRepository uploads, ConfirmedHolidayRepository holidays,
                             MismatchRepository mismatches, UserRepository users, WorkEntryRepository entries,
                             ExcelParserService parser, AttendancePolicyService policy, NotificationService notifications,
                             @Value("${validesk.upload-dir}") String uploadDir) {
        this.runs = runs;
        this.uploads = uploads;
        this.holidays = holidays;
        this.mismatches = mismatches;
        this.users = users;
        this.entries = entries;
        this.parser = parser;
        this.policy = policy;
        this.notifications = notifications;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath();
    }

    @Transactional
    public ValidationRun uploadAndPrepare(AppUser manager, List<MultipartFile> files, List<Long> fallbackEmployeeIds, String requestedPeriodLabel) {
        if (manager.getRole() != Role.MANAGER) {
            throw ApiException.forbidden("Only managers can upload Excel files");
        }
        if (files == null || files.isEmpty()) {
            throw ApiException.badRequest("At least one Excel file is required");
        }
        ValidationRun run = new ValidationRun();
        run.setManager(manager);
        run.setPeriodLabel("PENDING");
        run = runs.save(run);

        List<String> warnings = new ArrayList<>();
        Set<LocalDate> candidateHolidays = new HashSet<>();
        LocalDate min = null;
        LocalDate max = null;
        String label = requestedPeriodLabel;

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            ParsedTimesheet parsed = parser.parse(file);
            if (parsed.days().isEmpty()) {
                warnings.add("No date rows found in " + file.getOriginalFilename());
                continue;
            }
            AppUser employee = matchEmployee(manager, parsed, fallbackEmployeeIds, i);
            min = min == null || parsed.startDate().isBefore(min) ? parsed.startDate() : min;
            max = max == null || parsed.endDate().isAfter(max) ? parsed.endDate() : max;
            label = label == null || label.isBlank() ? parsed.periodLabel() : label;
            warnings.addAll(parsed.warnings());
            for (ParsedDay day : parsed.days()) {
                if ("CH".equals(day.code())) {
                    candidateHolidays.add(day.date());
                }
            }
            saveUpload(run, employee, label, file);
        }

        if (min == null || max == null) {
            throw ApiException.badRequest("No valid uploaded timesheets found");
        }
        run.setPeriodLabel(label);
        run.setWarnings(String.join("\n", warnings));
        runs.save(run);

        AttendancePeriod period = policy.getOrCreatePeriod(manager, label, min, max);
        for (ExcelUpload upload : uploads.findByValidationRunId(run.getId())) {
            policy.ensureEntries(upload.getEmployee(), min, max, period);
        }
        for (LocalDate date : candidateHolidays.stream().sorted().toList()) {
            ConfirmedHoliday holiday = new ConfirmedHoliday();
            holiday.setValidationRun(run);
            holiday.setDate(date);
            holiday.setConfirmed(false);
            holidays.save(holiday);
        }
        if (candidateHolidays.isEmpty()) {
            runComparison(run.getId(), Set.of());
        }
        return runs.findById(run.getId()).orElseThrow();
    }

    @Transactional
    public ValidationRun confirmHolidaysAndCompare(AppUser manager, Long runId, Set<LocalDate> confirmedDates) {
        ValidationRun run = runForManager(manager, runId);
        List<ConfirmedHoliday> all = holidays.findByValidationRunIdOrderByDate(runId);
        Instant now = Instant.now();
        for (ConfirmedHoliday holiday : all) {
            holiday.setConfirmed(confirmedDates.contains(holiday.getDate()));
            holiday.setConfirmedAt(holiday.isConfirmed() ? now : null);
        }
        holidays.saveAll(all);
        runComparison(runId, confirmedDates);
        return runs.findById(runId).orElseThrow();
    }

    @Transactional
    public void deleteMismatch(AppUser manager, Long mismatchId) {
        Mismatch mismatch = mismatches.findById(mismatchId).orElseThrow(() -> ApiException.notFound("Mismatch not found"));
        if (mismatch.getEmployee().getManager() == null || !mismatch.getEmployee().getManager().getId().equals(manager.getId())) {
            throw ApiException.forbidden("Mismatch is not for this manager's team");
        }
        mismatch.setActive(false);
        mismatches.save(mismatch);
    }

    public ValidationRun runForManager(AppUser manager, Long runId) {
        ValidationRun run = runs.findById(runId).orElseThrow(() -> ApiException.notFound("Validation run not found"));
        if (!run.getManager().getId().equals(manager.getId())) {
            throw ApiException.forbidden("Validation run is not yours");
        }
        return run;
    }

    @Transactional
    public void runComparison(Long runId, Set<LocalDate> confirmedHolidayDates) {
        ValidationRun run = runs.findById(runId).orElseThrow(() -> ApiException.notFound("Validation run not found"));
        List<ExcelUpload> runUploads = uploads.findByValidationRunId(runId);
        List<Mismatch> newMismatches = new ArrayList<>();
        for (ExcelUpload upload : runUploads) {
            ParsedTimesheet parsed;
            try {
                parsed = parser.parse(Files.newInputStream(Path.of(upload.getFilePath())), upload.getOriginalFileName());
            } catch (IOException ex) {
                throw ApiException.badRequest("Unable to reopen uploaded file: " + upload.getOriginalFileName());
            }
            mismatches.deactivateForEmployeeAndRange(upload.getEmployee().getId(), parsed.startDate(), parsed.endDate());
            for (LocalDate holiday : confirmedHolidayDates) {
                entries.findByEmployeeIdAndDate(upload.getEmployee().getId(), holiday).ifPresent(entry -> {
                    policy.assertEditable(entry);
                    entry.setType(WorkType.LEAVE);
                    entry.setHoursWorked(0);
                    entry.setSource("CONFIRMED_HOLIDAY");
                    entry.setReasonCode("CH");
                    entries.save(entry);
                });
            }
            for (ParsedDay day : parsed.days()) {
                WorkEntry entry = entries.findByEmployeeIdAndDate(upload.getEmployee().getId(), day.date()).orElse(null);
                if (entry == null) {
                    newMismatches.add(mismatch(run, upload.getEmployee(), day.date(), MismatchField.TYPE, day.display(), "MISSING"));
                    continue;
                }
                if (entry.getType() != day.type()) {
                    newMismatches.add(mismatch(run, upload.getEmployee(), day.date(), MismatchField.TYPE, day.display(), display(entry.getType())));
                }
                if (entry.getHoursWorked() != day.hours()) {
                    newMismatches.add(mismatch(run, upload.getEmployee(), day.date(), MismatchField.HOURS, String.valueOf(day.hours()), String.valueOf(entry.getHoursWorked())));
                }
            }
        }
        mismatches.saveAll(newMismatches);
        run.setStatus(ValidationRunStatus.COMPLETED);
        run.setCompletedAt(Instant.now());
        runs.save(run);
        notifications.notify(run.getManager(), "VALIDATION_COMPLETED", "Excel validation completed with " + newMismatches.size() + " mismatches", "/manager/validation/" + run.getId());
    }

    private Mismatch mismatch(ValidationRun run, AppUser employee, LocalDate date, MismatchField field, String excel, String system) {
        Mismatch mismatch = new Mismatch();
        mismatch.setValidationRun(run);
        mismatch.setEmployee(employee);
        mismatch.setDate(date);
        mismatch.setField(field);
        mismatch.setExcelValue(excel);
        mismatch.setSystemValue(system);
        return mismatch;
    }

    private String display(WorkType type) {
        return type == WorkType.WORK ? "WORKING" : "LEAVE";
    }

    private AppUser matchEmployee(AppUser manager, ParsedTimesheet parsed, List<Long> fallbackEmployeeIds, int index) {
        Optional<AppUser> byCode = parsed.employeeHints().employeeCode() == null
                ? Optional.empty()
                : users.findByEmployeeCodeIgnoreCase(parsed.employeeHints().employeeCode());
        Optional<AppUser> byEmail = parsed.employeeHints().email() == null
                ? Optional.empty()
                : users.findByEmailIgnoreCase(parsed.employeeHints().email());
        Optional<AppUser> byName = parsed.employeeHints().name() == null
                ? Optional.empty()
                : users.findByNameIgnoreCase(parsed.employeeHints().name());
        Optional<AppUser> matched = byCode.or(() -> byEmail).or(() -> byName);
        if (matched.isEmpty() && fallbackEmployeeIds != null && index < fallbackEmployeeIds.size()) {
            matched = users.findById(fallbackEmployeeIds.get(index));
        }
        AppUser employee = matched.orElseThrow(() -> ApiException.badRequest("Could not match employee for " + parsed.fileName()));
        if (employee.getManager() == null || !employee.getManager().getId().equals(manager.getId())) {
            throw ApiException.forbidden("Uploaded employee is not in this manager's team: " + employee.getEmail());
        }
        return employee;
    }

    private void saveUpload(ValidationRun run, AppUser employee, String label, MultipartFile file) {
        try {
            Files.createDirectories(uploadDir.resolve(String.valueOf(run.getId())));
            String original = file.getOriginalFilename() == null ? "timesheet.xlsx" : file.getOriginalFilename();
            String safeName = original.replaceAll("[^A-Za-z0-9._-]", "_");
            Path target = uploadDir.resolve(String.valueOf(run.getId())).resolve(employee.getId() + "_" + System.nanoTime() + "_" + safeName);
            file.transferTo(target);
            ExcelUpload upload = new ExcelUpload();
            upload.setEmployee(employee);
            upload.setValidationRun(run);
            upload.setMonth(label);
            upload.setOriginalFileName(original);
            upload.setFilePath(target.toString());
            uploads.save(upload);
        } catch (IOException ex) {
            throw ApiException.badRequest("Unable to store uploaded file: " + file.getOriginalFilename());
        }
    }
}

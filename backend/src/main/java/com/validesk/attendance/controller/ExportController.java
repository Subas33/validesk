package com.validesk.attendance.controller;

import com.validesk.attendance.service.ExportService;
import com.validesk.attendance.service.CurrentUserService;
import com.validesk.attendance.service.ValidationService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exports")
@PreAuthorize("hasRole('MANAGER')")
public class ExportController {
    private final ExportService exports;
    private final ValidationService validationService;
    private final CurrentUserService currentUser;

    public ExportController(ExportService exports, ValidationService validationService, CurrentUserService currentUser) {
        this.exports = exports;
        this.validationService = validationService;
        this.currentUser = currentUser;
    }

    @GetMapping("/validation-runs/{id}.csv")
    public ResponseEntity<byte[]> csv(@PathVariable Long id) {
        validationService.runForManager(currentUser.get(), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("validation-" + id + ".csv").build().toString())
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(exports.validationCsv(id));
    }

    @GetMapping("/validation-runs/{id}.xlsx")
    public ResponseEntity<byte[]> xlsx(@PathVariable Long id) {
        validationService.runForManager(currentUser.get(), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("validation-" + id + ".xlsx").build().toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(exports.validationXlsx(id));
    }
}

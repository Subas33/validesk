package com.validesk.attendance.service;

import com.validesk.attendance.model.Mismatch;
import com.validesk.attendance.model.ValidationRun;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.repository.ValidationRunRepository;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class ExportService {
    private final ValidationRunRepository runs;
    private final MismatchRepository mismatches;

    public ExportService(ValidationRunRepository runs, MismatchRepository mismatches) {
        this.runs = runs;
        this.mismatches = mismatches;
    }

    public byte[] validationCsv(Long runId) {
        ValidationRun run = runs.findById(runId).orElseThrow(() -> ApiException.notFound("Validation run not found"));
        StringBuilder csv = new StringBuilder("Employee,Date,Field,Excel,System,Period\n");
        for (Mismatch mismatch : mismatches.findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(runId)) {
            csv.append(escape(mismatch.getEmployee().getName())).append(',')
                    .append(mismatch.getDate()).append(',')
                    .append(mismatch.getField()).append(',')
                    .append(escape(mismatch.getExcelValue())).append(',')
                    .append(escape(mismatch.getSystemValue())).append(',')
                    .append(escape(run.getPeriodLabel())).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] validationXlsx(Long runId) {
        ValidationRun run = runs.findById(runId).orElseThrow(() -> ApiException.notFound("Validation run not found"));
        List<Mismatch> rows = mismatches.findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(runId);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Mismatches");
            Row header = sheet.createRow(0);
            List<String> headers = List.of("Employee", "Date", "Field", "Excel", "System", "Period");
            for (int i = 0; i < headers.size(); i++) {
                header.createCell(i).setCellValue(headers.get(i));
            }
            int rowIndex = 1;
            for (Mismatch mismatch : rows) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(mismatch.getEmployee().getName());
                row.createCell(1).setCellValue(mismatch.getDate().toString());
                row.createCell(2).setCellValue(mismatch.getField().name());
                row.createCell(3).setCellValue(mismatch.getExcelValue());
                row.createCell(4).setCellValue(mismatch.getSystemValue());
                row.createCell(5).setCellValue(run.getPeriodLabel());
            }
            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception ex) {
            throw ApiException.badRequest("Unable to export XLSX");
        }
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

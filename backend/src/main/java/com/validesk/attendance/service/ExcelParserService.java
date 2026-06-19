package com.validesk.attendance.service;

import com.validesk.attendance.model.WorkType;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ExcelParserService {
    private static final DateTimeFormatter SHORT_DATE = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("d MMM ")
            .appendValueReduced(ChronoField.YEAR, 2, 2, 2000)
            .toFormatter(Locale.ENGLISH);

    private final DataFormatter formatter = new DataFormatter(Locale.ENGLISH);

    public ParsedTimesheet parse(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return parse(inputStream, file.getOriginalFilename());
        } catch (IOException ex) {
            throw ApiException.badRequest("Unable to read Excel file: " + ex.getMessage());
        }
    }

    public ParsedTimesheet parse(InputStream inputStream, String fileName) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            List<ParsedDay> days = new ArrayList<>();
            List<String> warnings = new ArrayList<>();
            EmployeeHints hints = extractEmployeeHints(sheet);
            for (int rowIndex = 0; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                for (int col = row.getFirstCellNum(); col >= 0 && col < row.getLastCellNum(); col++) {
                    if (!"Date".equalsIgnoreCase(cellText(row.getCell(col)).trim())) {
                        continue;
                    }
                    Row valueRow = sheet.getRow(rowIndex + 2);
                    if (valueRow == null) {
                        continue;
                    }
                    for (int dateCol = col + 1; dateCol < row.getLastCellNum(); dateCol++) {
                        Cell dateCell = row.getCell(dateCol);
                        LocalDate date = readDate(dateCell);
                        if (date == null) {
                            continue;
                        }
                        String code = cellText(valueRow.getCell(dateCol)).trim().toUpperCase(Locale.ENGLISH);
                        ParsedValue value = mapCode(code, date, warnings);
                        days.add(new ParsedDay(date, code.isBlank() ? "BLANK" : code, value.type(), value.hours(), value.display()));
                    }
                }
            }
            days.sort(Comparator.comparing(ParsedDay::date));
            if (days.isEmpty()) {
                warnings.add("No date blocks found in " + fileName);
            }
            String label = extractPeriodLabel(sheet, days);
            return new ParsedTimesheet(fileName, sheet.getSheetName(), label, hints, days, warnings);
        } catch (Exception ex) {
            throw ApiException.badRequest("Invalid Excel workbook: " + ex.getMessage());
        }
    }

    private ParsedValue mapCode(String code, LocalDate date, List<String> warnings) {
        if (code == null || code.isBlank()) {
            return new ParsedValue(WorkType.WORK, 8, "WORKING");
        }
        return switch (code) {
            case "WH", "CH", "LT", "CO" -> new ParsedValue(WorkType.LEAVE, 0, "LEAVE");
            default -> {
                warnings.add("Unknown code '" + code + "' on " + date + "; treated as LEAVE 0h");
                yield new ParsedValue(WorkType.LEAVE, 0, "LEAVE");
            }
        };
    }

    private EmployeeHints extractEmployeeHints(Sheet sheet) {
        String name = null;
        String email = null;
        String employeeCode = null;
        for (int rowIndex = 0; rowIndex <= Math.min(sheet.getLastRowNum(), 20); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            for (int col = row.getFirstCellNum(); col >= 0 && col < row.getLastCellNum(); col++) {
                String text = cellText(row.getCell(col)).trim();
                String lower = text.toLowerCase(Locale.ENGLISH);
                if (lower.contains("name of the employee")) {
                    name = valueAfterLabel(row, col, text);
                } else if (lower.contains("email") && !lower.contains("manager")) {
                    email = valueAfterLabel(row, col, text);
                } else if (lower.contains("employee id")) {
                    employeeCode = valueAfterLabel(row, col, text);
                }
            }
        }
        return new EmployeeHints(blankToNull(name), blankToNull(email), blankToNull(employeeCode));
    }

    private String valueAfterLabel(Row row, int labelCol, String text) {
        int colon = text.indexOf(':');
        if (colon >= 0 && colon + 1 < text.length()) {
            String suffix = text.substring(colon + 1).trim();
            if (!suffix.isBlank()) {
                return suffix;
            }
        }
        for (int col = labelCol + 1; col < Math.min(labelCol + 5, row.getLastCellNum()); col++) {
            String value = cellText(row.getCell(col)).trim();
            if (!value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String extractPeriodLabel(Sheet sheet, List<ParsedDay> days) {
        if (sheet.getSheetName() != null && !sheet.getSheetName().isBlank()) {
            return sheet.getSheetName();
        }
        if (!days.isEmpty()) {
            LocalDate first = days.get(0).date();
            LocalDate last = days.get(days.size() - 1).date();
            return first + "_" + last;
        }
        return "UNKNOWN";
    }

    private LocalDate readDate(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return DateUtil.getJavaDate(cell.getNumericCellValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        String text = cellText(cell).trim();
        if (text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(text, SHORT_DATE);
            } catch (DateTimeParseException ignoredAgain) {
                return null;
            }
        }
    }

    private String cellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell);
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record ParsedValue(WorkType type, int hours, String display) {
    }

    public record EmployeeHints(String name, String email, String employeeCode) {
    }

    public record ParsedDay(LocalDate date, String code, WorkType type, int hours, String display) {
    }

    public record ParsedTimesheet(String fileName, String sheetName, String periodLabel, EmployeeHints employeeHints,
                                  List<ParsedDay> days, List<String> warnings) {
        public LocalDate startDate() {
            return days.stream().map(ParsedDay::date).min(LocalDate::compareTo).orElseThrow();
        }

        public LocalDate endDate() {
            return days.stream().map(ParsedDay::date).max(LocalDate::compareTo).orElseThrow();
        }
    }
}

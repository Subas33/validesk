package com.validesk.attendance.service;

import com.validesk.attendance.model.WorkType;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelParserServiceTest {
    private final ExcelParserService parser = new ExcelParserService();

    @Test
    void parsesGeWeeklyBlocksAndWorkbookDates() throws Exception {
        byte[] workbook = workbookBytes();

        ExcelParserService.ParsedTimesheet parsed = parser.parse(new ByteArrayInputStream(workbook), "ge-june.xlsx");

        assertThat(parsed.periodLabel()).isEqualTo("JUNE2026");
        assertThat(parsed.startDate()).isEqualTo(LocalDate.of(2026, 5, 26));
        assertThat(parsed.endDate()).isEqualTo(LocalDate.of(2026, 6, 25));
        assertThat(parsed.days()).hasSize(31);
        assertThat(day(parsed.days(), LocalDate.of(2026, 6, 1)).type()).isEqualTo(WorkType.WORK);
        assertThat(day(parsed.days(), LocalDate.of(2026, 6, 1)).hours()).isEqualTo(8);
        assertThat(day(parsed.days(), LocalDate.of(2026, 6, 6)).type()).isEqualTo(WorkType.LEAVE);
        assertThat(day(parsed.days(), LocalDate.of(2026, 6, 6)).hours()).isEqualTo(0);
        assertThat(day(parsed.days(), LocalDate.of(2026, 5, 28)).code()).isEqualTo("CH");
    }

    private ExcelParserService.ParsedDay day(List<ExcelParserService.ParsedDay> days, LocalDate date) {
        return days.stream().filter(day -> day.date().equals(date)).findFirst().orElseThrow();
    }

    private byte[] workbookBytes() throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("JUNE2026");
            sheet.createRow(2).createCell(2).setCellValue("\"GE Healthcare Global Private Limited\" Timesheet for the period of JUNE'2026");
            LocalDate date = LocalDate.of(2026, 5, 26);
            int[] dateRows = {11, 15, 19, 23, 28};
            for (int block = 0; block < dateRows.length; block++) {
                Row dateRow = sheet.createRow(dateRows[block]);
                Row dayRow = sheet.createRow(dateRows[block] + 1);
                Row valueRow = sheet.createRow(dateRows[block] + 2);
                dateRow.createCell(2).setCellValue("Date");
                dayRow.createCell(2).setCellValue("Day");
                valueRow.createCell(2).setCellValue(block == 0 ? "" : "Hours");
                int daysInBlock = block == 4 ? 3 : 7;
                for (int i = 0; i < daysInBlock; i++) {
                    dateRow.createCell(3 + i).setCellValue(java.sql.Date.valueOf(date));
                    dayRow.createCell(3 + i).setCellValue(date.getDayOfWeek().name());
                    if (date.equals(LocalDate.of(2026, 5, 28))) {
                        valueRow.createCell(3 + i).setCellValue("CH");
                    } else if (date.getDayOfWeek().getValue() >= 6) {
                        valueRow.createCell(3 + i).setCellValue("WH");
                    }
                    date = date.plusDays(1);
                }
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }
}

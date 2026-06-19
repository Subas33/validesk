package com.validesk.attendance.repository;

import com.validesk.attendance.model.ExcelUpload;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExcelUploadRepository extends JpaRepository<ExcelUpload, Long> {
    List<ExcelUpload> findByValidationRunId(Long validationRunId);
}

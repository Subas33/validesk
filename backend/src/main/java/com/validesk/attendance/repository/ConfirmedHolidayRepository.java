package com.validesk.attendance.repository;

import com.validesk.attendance.model.ConfirmedHoliday;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfirmedHolidayRepository extends JpaRepository<ConfirmedHoliday, Long> {
    List<ConfirmedHoliday> findByValidationRunIdOrderByDate(Long validationRunId);

    List<ConfirmedHoliday> findByValidationRunIdAndConfirmedTrue(Long validationRunId);

    void deleteByValidationRunIdAndDateNotIn(Long validationRunId, Collection<LocalDate> dates);
}

package com.validesk.attendance.repository;

import com.validesk.attendance.model.WorkEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkEntryRepository extends JpaRepository<WorkEntry, Long> {
    Optional<WorkEntry> findByEmployeeIdAndDate(Long employeeId, LocalDate date);

    List<WorkEntry> findByEmployeeIdAndDateBetweenOrderByDate(Long employeeId, LocalDate start, LocalDate end);

    List<WorkEntry> findByEmployeeManagerIdAndDateBetweenOrderByEmployeeNameAscDateAsc(Long managerId, LocalDate start, LocalDate end);

    List<WorkEntry> findByPeriodId(Long periodId);
}

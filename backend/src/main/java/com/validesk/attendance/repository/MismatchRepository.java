package com.validesk.attendance.repository;

import com.validesk.attendance.model.Mismatch;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MismatchRepository extends JpaRepository<Mismatch, Long> {
    List<Mismatch> findByValidationRunIdAndActiveTrueOrderByEmployeeNameAscDateAsc(Long validationRunId);

    List<Mismatch> findByEmployeeManagerIdAndActiveTrueOrderByEmployeeNameAscDateAsc(Long managerId);

    long countByEmployeeIdAndActiveTrue(Long employeeId);

    @Modifying
    @Query("""
            update Mismatch m
               set m.active = false
             where m.employee.id = :employeeId
               and m.active = true
               and m.date between :start and :end
            """)
    int deactivateForEmployeeAndRange(@Param("employeeId") Long employeeId, @Param("start") LocalDate start, @Param("end") LocalDate end);
}

package com.validesk.attendance.repository;

import com.validesk.attendance.model.AttendancePeriod;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendancePeriodRepository extends JpaRepository<AttendancePeriod, Long> {
    Optional<AttendancePeriod> findByManagerIdAndLabel(Long managerId, String label);

    List<AttendancePeriod> findByManagerIdOrderByStartDateDesc(Long managerId);
}

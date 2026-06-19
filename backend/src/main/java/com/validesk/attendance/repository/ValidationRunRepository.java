package com.validesk.attendance.repository;

import com.validesk.attendance.model.ValidationRun;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ValidationRunRepository extends JpaRepository<ValidationRun, Long> {
    List<ValidationRun> findByManagerIdOrderByCreatedAtDesc(Long managerId);
}

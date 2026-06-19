package com.validesk.attendance.repository;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmailIgnoreCase(String email);

    Optional<AppUser> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<AppUser> findByNameIgnoreCase(String name);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    List<AppUser> findByRoleOrderByName(Role role);

    List<AppUser> findByManagerIdOrderByName(Long managerId);
}

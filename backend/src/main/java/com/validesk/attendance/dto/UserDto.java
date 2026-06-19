package com.validesk.attendance.dto;

import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;

public record UserDto(Long id, String name, String email, Role role, Long managerId, String employeeCode) {
    public static UserDto from(AppUser user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getManager() == null ? null : user.getManager().getId(),
                user.getEmployeeCode()
        );
    }
}

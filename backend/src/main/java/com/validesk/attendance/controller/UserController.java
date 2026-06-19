package com.validesk.attendance.controller;

import com.validesk.attendance.dto.UserDto;
import com.validesk.attendance.model.AppUser;
import com.validesk.attendance.model.Role;
import com.validesk.attendance.repository.MismatchRepository;
import com.validesk.attendance.repository.UserRepository;
import com.validesk.attendance.service.CurrentUserService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserRepository users;
    private final CurrentUserService currentUser;
    private final MismatchRepository mismatches;

    public UserController(UserRepository users, CurrentUserService currentUser, MismatchRepository mismatches) {
        this.users = users;
        this.currentUser = currentUser;
        this.mismatches = mismatches;
    }

    @GetMapping("/me")
    public UserDto me() {
        return UserDto.from(currentUser.get());
    }

    @GetMapping("/managers")
    public List<UserDto> managers() {
        return users.findByRoleOrderByName(Role.MANAGER).stream().map(UserDto::from).toList();
    }

    @GetMapping("/team")
    @PreAuthorize("hasRole('MANAGER')")
    public List<TeamMemberDto> team() {
        AppUser manager = currentUser.get();
        return users.findByManagerIdOrderByName(manager.getId()).stream()
                .map(user -> new TeamMemberDto(UserDto.from(user), mismatches.countByEmployeeIdAndActiveTrue(user.getId())))
                .toList();
    }

    public record TeamMemberDto(UserDto user, long activeMismatchCount) {
    }
}

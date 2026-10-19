package com.planio.app.controllers;

import com.planio.app.dto.AdminInfoDTO;
import com.planio.app.dto.UserDTO;
import com.planio.app.entity.Roles;
import com.planio.app.services.AdminService;
import com.planio.app.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final AdminService adminService;

    @GetMapping("/users")
    public Page<UserDTO> getUsers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Roles role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminService.getUsers(search, role, page, size);
    }

    @GetMapping("/stats")
    public AdminInfoDTO getStats() {
        return adminService.getStats();
    }

    @PutMapping("/users/{id}/role")
    public UserDTO changeRole(@PathVariable Long id, @RequestParam Roles role) {
        return adminService.updateRole(id, role);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id, @RequestParam String confirmEmail) {
        adminService.deleteUser(id, confirmEmail);
    }

}
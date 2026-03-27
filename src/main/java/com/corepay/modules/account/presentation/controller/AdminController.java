package com.corepay.modules.account.presentation.controller;

import com.corepay.modules.account.application.dto.response.AdminUserResponse;
import com.corepay.modules.account.application.service.AdminUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService adminUserService;

    public AdminController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(adminUserService.getUsers(page, size));
    }

    @PostMapping("/users/{id}/lock")
    public ResponseEntity<Void> lockUser(@PathVariable String id) {
        adminUserService.lockUser(id);
        return ResponseEntity.ok().build();
    }
}
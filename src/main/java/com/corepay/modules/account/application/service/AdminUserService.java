package com.corepay.modules.account.application.service;

import com.corepay.modules.account.application.dto.response.AdminUserResponse;
import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.domain.port.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getUsers(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        return userRepository.findPage(safePage, safeSize).stream()
                .map(user -> new AdminUserResponse(
                        user.getId(),
                        user.getUsername(),
                        user.getRole(),
                        user.getStatus().name()
                ))
                .toList();
    }

    @Transactional
    public void lockUser(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.lock();
        userRepository.save(user);
    }
}

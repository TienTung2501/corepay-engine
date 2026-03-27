package com.corepay.modules.account.domain.port;

import com.corepay.modules.account.domain.entity.User;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    User save(User user);
    Optional<User> findById(String id);
    Optional<User> findByUsername(String username);
    List<User> findAll();
    List<User> findPage(int page, int size);
    boolean existsByUsername(String username);
}
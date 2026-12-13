package com.hacktrack.users.repository;

import com.hacktrack.users.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    // Serialize login against password replacement until its session is persisted.
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_READ)
    Optional<User> findForLoginByEmail(String email);

    boolean existsByEmail(String email);
}

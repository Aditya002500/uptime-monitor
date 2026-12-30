package com.site.uptime.repository;

import com.site.uptime.domain.Monitor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {
    List<Monitor> findByEnabledTrueAndOwnerEmailIsNotNull();
    List<Monitor> findByOwnerEmail(String email);
    java.util.Optional<Monitor> findByIdAndOwnerEmail(Long id, String email);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Monitor> findLockedById(Long id);
}

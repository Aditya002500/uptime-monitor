package com.site.uptime.repository;

import com.site.uptime.domain.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    Optional<Incident> findByMonitorIdAndResolvedAtIsNull(Long monitorId);
    List<Incident> findTop100ByMonitorIdOrderByStartedAtDesc(Long monitorId);
}

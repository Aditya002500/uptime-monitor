package com.site.uptime.repository;

import com.site.uptime.domain.CheckResult;
import org.springframework.data.jpa.repository.JpaRepository;

import com.site.uptime.web.dto.StatusResponse;

public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {

    interface Metrics {
        long getChecks();
        Double getUptimePercent();
        Double getAverageLatencyMs();
    }

    @org.springframework.data.jpa.repository.Query("""
        select count(c) as checks, avg(case when c.success = true then 100.0 else 0.0 end) as uptimePercent,
               avg(c.latencyMs) as averageLatencyMs from CheckResult c where c.monitor.id = :id
        """)
    Metrics metrics(Long id);

    interface Sample {
        java.time.Instant getCheckedAt();
        boolean isSuccess();
        Integer getStatusCode();
        long getLatencyMs();
        String getMessage();
    }

    java.util.List<Sample> findByMonitorIdOrderByCheckedAtDescIdDesc(Long id, org.springframework.data.domain.Pageable page);

    @org.springframework.data.jpa.repository.Query("""
        select new com.site.uptime.web.dto.StatusResponse(m, c)
        from Monitor m left join CheckResult c on c.monitor = m and c.checkedAt = m.lastCheckedAt
        where m.ownerEmail = :email order by m.id
        """)
    java.util.List<StatusResponse> status(String email);
}

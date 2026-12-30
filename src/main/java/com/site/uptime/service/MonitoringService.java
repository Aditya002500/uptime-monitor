package com.site.uptime.service;

import com.site.uptime.domain.*;
import com.site.uptime.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MonitoringService {
    private final MonitorRepository monitors;
    private final CheckResultRepository results;
    private final IncidentRepository incidents;
    private final HealthCheckService checks;
    private final AlertService alerts;
    private final TransactionTemplate transactions;

    public MonitoringService(MonitorRepository monitors, CheckResultRepository results,
                             IncidentRepository incidents, HealthCheckService checks,
                             AlertService alerts, TransactionTemplate transactions) {
        this.monitors = monitors;
        this.results = results;
        this.incidents = incidents;
        this.checks = checks;
        this.alerts = alerts;
        this.transactions = transactions;
    }

    public void runCheck(Monitor monitor) {
        CheckResult result = checks.check(monitor);
        Boolean changed = transactions.execute(tx -> {
            Monitor current = monitors.findLockedById(monitor.getId()).orElse(null);
            if (current == null || (current.getLastCheckedAt() != null
                    && !result.getCheckedAt().isAfter(current.getLastCheckedAt()))) return false;
            current.setLastCheckedAt(result.getCheckedAt());
            results.save(result);
            var open = incidents.findByMonitorIdAndResolvedAtIsNull(current.getId());
            if (result.isSuccess() && open.isPresent()) {
                open.get().resolve(result.getCheckedAt());
                return true;
            }
            if (!result.isSuccess() && open.isEmpty()) {
                incidents.save(new Incident(current, result.getCheckedAt()));
                return true;
            }
            return false;
        });
        if (Boolean.TRUE.equals(changed)) alerts.onStateChange(monitor, result);
    }
}

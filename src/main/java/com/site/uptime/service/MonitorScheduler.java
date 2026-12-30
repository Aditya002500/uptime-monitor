package com.site.uptime.service;

import com.site.uptime.domain.Monitor;
import com.site.uptime.repository.MonitorRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;
import java.util.concurrent.*;

@Component
public class MonitorScheduler {
    private final MonitorRepository monitors;
    private final MonitoringService service;
    private final ExecutorService workers = Executors.newFixedThreadPool(8);
    private final Set<Long> pending = ConcurrentHashMap.newKeySet();

    public MonitorScheduler(MonitorRepository monitors, MonitoringService service) {
        this.monitors = monitors;
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.tick-ms:1000}")
    public void tick() {
        Instant now = Instant.now();
        for (Monitor m : monitors.findByEnabledTrueAndOwnerEmailIsNotNull()) {
            if (!m.isDue(now) || !pending.add(m.getId())) continue;
            workers.submit(() -> {
                try {
                    service.runCheck(m);
                } catch (Exception e) {
                    LoggerFactory.getLogger(MonitorScheduler.class).error("Check failed for {}", m.getId(), e);
                } finally {
                    pending.remove(m.getId());
                }
            });
        }
    }

    @PreDestroy
    void stop() { workers.shutdownNow(); }
}

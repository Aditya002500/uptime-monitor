package com.site.uptime.web;

import com.site.uptime.domain.Monitor;
import com.site.uptime.repository.CheckResultRepository;
import com.site.uptime.repository.IncidentRepository;
import com.site.uptime.repository.MonitorRepository;
import com.site.uptime.service.HealthCheckService;
import org.springframework.beans.factory.annotation.Value;
import com.site.uptime.domain.Incident;
import java.security.Principal;
import org.springframework.data.domain.PageRequest;
import com.site.uptime.service.MonitoringService;
import com.site.uptime.web.dto.CreateMonitorRequest;
import com.site.uptime.web.dto.MonitorResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/monitors")
public class MonitorController {

    @Value("${MONITOR_HOSTS:}")
    private List<String> allowedHosts;

    private final MonitorRepository monitorRepository;
    private final CheckResultRepository results;
    private final IncidentRepository incidents;
    private final MonitoringService monitoringService;

    public MonitorController(MonitorRepository monitorRepository, MonitoringService monitoringService,
                             CheckResultRepository results, IncidentRepository incidents) {
        this.results = results;
        this.incidents = incidents;
        this.monitorRepository = monitorRepository;
        this.monitoringService = monitoringService;
    }

    @GetMapping
    public List<MonitorResponse> list(Principal user) {
        return monitorRepository.findByOwnerEmail(user.getName()).stream().map(MonitorResponse::from).toList();
    }

    @GetMapping("/{id}")
    public MonitorResponse get(Principal user, @PathVariable Long id) {
        return MonitorResponse.from(find(id, user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitorResponse create(Principal user, @Valid @RequestBody CreateMonitorRequest req) {
        try {
            String host = HealthCheckService.host(req.type(), req.target());
            if (!allowedHosts.isEmpty() && allowedHosts.stream().noneMatch(host::equalsIgnoreCase))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Monitor monitor = new Monitor(req.name(), req.type(), req.target(),
                req.intervalSeconds(), req.expectedStatus(), req.timeoutMs());
        monitor.setOwnerEmail(user.getName());
        return MonitorResponse.from(monitorRepository.save(monitor));
    }

    /** Trigger an immediate check instead of waiting for the scheduler — handy for demos. */
    @PostMapping("/{id}/check")
    public ResponseEntity<Void> checkNow(Principal user, @PathVariable Long id) {
        monitoringService.runCheck(find(id, user));
        return ResponseEntity.accepted().build();
    }

    @PatchMapping("/{id}/enabled")
    public MonitorResponse setEnabled(Principal user, @PathVariable Long id, @RequestParam boolean value) {
        Monitor m = find(id, user);
        m.setEnabled(value);
        return MonitorResponse.from(monitorRepository.save(m));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal user, @PathVariable Long id) {
        monitorRepository.delete(find(id, user));
    }

    @GetMapping("/{id}/analytics")
    public CheckResultRepository.Metrics analytics(Principal user, @PathVariable Long id) {
        return results.metrics(find(id, user).getId());
    }

    @GetMapping("/{id}/history")
    public List<CheckResultRepository.Sample> history(Principal user, @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page) {
        if (page < 0 || page > Integer.MAX_VALUE / 50) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return results.findByMonitorIdOrderByCheckedAtDescIdDesc(find(id, user).getId(), PageRequest.of(page, 50));
    }

    @GetMapping("/{id}/incidents")
    public List<Incident> incidents(Principal user, @PathVariable Long id) {
        return incidents.findTop100ByMonitorIdOrderByStartedAtDesc(find(id, user).getId());
    }

    private Monitor find(Long id, Principal user) {
        return monitorRepository.findByIdAndOwnerEmail(id, user.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor " + id + " not found"));
    }
}

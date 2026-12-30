package com.site.uptime.web;

import com.site.uptime.repository.CheckResultRepository;
import com.site.uptime.web.dto.StatusResponse;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
public class StatusController {
    private final CheckResultRepository results;

    public StatusController(CheckResultRepository results) { this.results = results; }

    @GetMapping("/api/status")
    public List<StatusResponse> all(Principal user) {
        return results.status(user.getName());
    }
}

package com.site.uptime.web.dto;

import com.site.uptime.domain.CheckResult;
import com.site.uptime.domain.Monitor;

import java.time.Instant;

/** Current status of a monitor for the dashboard: is it up, latency, when last seen. */
public record StatusResponse(
        Long monitorId,
        String name,
        String target,
        String status,       // UP, DOWN, or UNKNOWN (never checked yet)
        Long latencyMs,
        Integer statusCode,
        Instant lastCheckedAt,
        String message
) {
    public StatusResponse(Monitor m, CheckResult latest) {
        this(m.getId(), m.getName(), m.getTarget(),
                latest == null ? "UNKNOWN" : latest.isSuccess() ? "UP" : "DOWN",
                latest == null ? null : latest.getLatencyMs(),
                latest == null ? null : latest.getStatusCode(),
                latest == null ? null : latest.getCheckedAt(),
                latest == null ? "Not checked yet" : latest.getMessage());
    }
}

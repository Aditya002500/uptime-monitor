package com.site.uptime.web.dto;

import com.site.uptime.domain.MonitorType;
import jakarta.validation.constraints.*;

public record CreateMonitorRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull MonitorType type,
        @NotBlank @Size(max = 255) String target,
        @Min(5) @Max(86400) Integer intervalSeconds,
        @Min(100) @Max(599) Integer expectedStatus,
        @Min(100) @Max(30000) Integer timeoutMs
) {
    public CreateMonitorRequest {
        if (intervalSeconds == null) intervalSeconds = 60;
        if (timeoutMs == null) timeoutMs = 5000;
        if (expectedStatus == null && type == MonitorType.HTTP) expectedStatus = 200;
    }
}

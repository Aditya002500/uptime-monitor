package com.site.uptime.service;

import com.site.uptime.domain.CheckResult;
import com.site.uptime.domain.Monitor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AlertService {
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private final JavaMailSender sender;
    private final String from;

    public AlertService(ObjectProvider<JavaMailSender> sender,
                        @Value("${MAIL_FROM:uptime@localhost}") String from) {
        this.sender = sender.getIfAvailable();
        this.from = from;
    }

    public void onStateChange(Monitor monitor, CheckResult result) {
        String state = result.isSuccess() ? "RECOVERED" : "DOWN";
        log.warn("Monitor {} {}", monitor.getId(), state);
        if (sender == null) return;
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(monitor.getOwnerEmail());
        mail.setSubject("Uptime Monitor - " + state);
        mail.setText(monitor.getName() + " is " + state + " at " + result.getCheckedAt()
                + "\n" + result.getMessage() + " (" + result.getLatencyMs() + " ms)");
        try {
            sender.send(mail);
        } catch (MailException e) {
            log.error("Notification failed for monitor {}", monitor.getId(), e);
        }
    }
}

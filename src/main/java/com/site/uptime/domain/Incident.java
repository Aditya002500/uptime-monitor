package com.site.uptime.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Monitor monitor;
    @Column(nullable = false)
    private Instant startedAt;
    private Instant resolvedAt;

    protected Incident() {}
    public Incident(Monitor monitor, Instant startedAt) {
        this.monitor = monitor;
        this.startedAt = startedAt;
    }

    public Long getId() { return id; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void resolve(Instant at) { resolvedAt = at; }
}

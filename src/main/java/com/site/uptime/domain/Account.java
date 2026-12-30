package com.site.uptime.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {
    @Id @Column(length = 254)
    private String email;
    @Column(nullable = false, length = 100)
    private String passwordHash;

    protected Account() {}

    public Account(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public String passwordHash() { return passwordHash; }
}

package com.jobconnect.jobs.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String name;
    @Column(name = "logo_text", nullable = false, length = 20) private String logoText;

    protected Company() {}
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getLogoText() { return logoText; }
}

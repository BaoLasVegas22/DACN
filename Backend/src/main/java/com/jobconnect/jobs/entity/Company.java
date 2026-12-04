package com.jobconnect.jobs.entity;

import com.jobconnect.auth.entity.UserAccount;
import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String name;
    @Column(name = "logo_text", nullable = false, length = 20) private String logoText;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id") private UserAccount owner;
    @Column(length = 2000) private String description;
    @Column(length = 150) private String location;
    @Column(length = 255) private String website;
    @Column(name = "company_size", length = 80) private String companySize;

    protected Company() {}
    public Company(UserAccount owner, String name, String logoText) {
        this.owner = owner; this.name = name; this.logoText = logoText;
    }
    public void update(String name, String logoText, String description, String location, String website, String companySize) {
        this.name = name; this.logoText = logoText; this.description = description;
        this.location = location; this.website = website; this.companySize = companySize;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getLogoText() { return logoText; }
    public UserAccount getOwner() { return owner; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public String getWebsite() { return website; }
    public String getCompanySize() { return companySize; }
}

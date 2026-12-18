package com.calderbridge.banking.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "branch")
public class Branch {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "branch_ref", nullable = false, unique = true, length = 16)
    private String branchRef;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(length = 80)
    private String town;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Region region;
    @Column(name = "sort_code", length = 8)
    private String sortCode;
    @Column(name = "opened_on")
    private LocalDate openedOn;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Branch() {}

    public Long getId() { return id; }
    public String getBranchRef() { return branchRef; }
    public String getName() { return name; }
    public String getTown() { return town; }
    public Region getRegion() { return region; }
    public String getSortCode() { return sortCode; }
    public LocalDate getOpenedOn() { return openedOn; }
    public Instant getCreatedAt() { return createdAt; }
}

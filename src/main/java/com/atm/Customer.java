package com.atm;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String customerId; // e.g. "CUST001"

    private String fullName;
    private int pin;
    private int failedAttempts;
    private boolean locked;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Account> accounts;

    public Customer() {}

    public Customer(String customerId, String fullName, int pin) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.pin = pin;
        this.failedAttempts = 0;
        this.locked = false;
    }

    public boolean validatePin(int pin) { return this.pin == pin; }

    public void incrementFailedAttempts() {
        this.failedAttempts++;
        if (this.failedAttempts >= 3) this.locked = true;
    }

    public void resetFailedAttempts() { this.failedAttempts = 0; }

    public Long getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getFullName() { return fullName; }
    public int getPin() { return pin; }
    public void setPin(int pin) { this.pin = pin; }
    public int getFailedAttempts() { return failedAttempts; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public List<Account> getAccounts() { return accounts; }
}

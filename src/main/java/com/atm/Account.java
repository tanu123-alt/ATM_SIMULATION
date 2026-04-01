package com.atm;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    private AccountType accountType; // SAVINGS or CURRENT

    private double balance;
    private double dailyWithdrawalTotal;
    private LocalDate lastWithdrawalDate;
    private double dailyWithdrawalLimit;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Transaction> transactions;

    public Account() {}

    public Account(String accountNumber, AccountType accountType, double initialBalance, double dailyWithdrawalLimit, Customer customer) {
        this.accountNumber = accountNumber;
        this.accountType = accountType;
        this.balance = initialBalance;
        this.dailyWithdrawalLimit = dailyWithdrawalLimit;
        this.dailyWithdrawalTotal = 0;
        this.lastWithdrawalDate = null;
        this.customer = customer;
    }

    public boolean canWithdraw(double amount) {
        // Reset daily total if it's a new day
        if (lastWithdrawalDate == null || !lastWithdrawalDate.equals(LocalDate.now())) {
            dailyWithdrawalTotal = 0;
        }
        return amount > 0 && balance >= amount && (dailyWithdrawalTotal + amount) <= dailyWithdrawalLimit;
    }

    public boolean withdraw(double amount) {
        if (canWithdraw(amount)) {
            if (lastWithdrawalDate == null || !lastWithdrawalDate.equals(LocalDate.now())) {
                dailyWithdrawalTotal = 0;
                lastWithdrawalDate = LocalDate.now();
            }
            balance -= amount;
            dailyWithdrawalTotal += amount;
            return true;
        }
        return false;
    }

    public void deposit(double amount) {
        if (amount > 0) balance += amount;
    }

    // Getters & Setters
    public String getAccountNumber() { return accountNumber; }
    public AccountType getAccountType() { return accountType; }
    public double getBalance() { return balance; }
    public double getDailyWithdrawalLimit() { return dailyWithdrawalLimit; }
    public double getDailyWithdrawalTotal() {
        if (lastWithdrawalDate == null || !lastWithdrawalDate.equals(LocalDate.now())) return 0;
        return dailyWithdrawalTotal;
    }
    public LocalDate getLastWithdrawalDate() { return lastWithdrawalDate; }
    public Customer getCustomer() { return customer; }
    public List<Transaction> getTransactions() { return transactions; }

    public enum AccountType { SAVINGS, CURRENT }
}

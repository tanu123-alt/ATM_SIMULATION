package com.atm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

public class AccountTest {

    private Customer customer;
    private Account savings;
    private Account current;

    @BeforeEach
    public void setup() {
        customer = new Customer("TEST001", "Test User", 1234);
        savings = new Account("SAV-TEST", Account.AccountType.SAVINGS, 1000.0, 5000.0, customer);
        current = new Account("CUR-TEST", Account.AccountType.CURRENT, 5000.0, 20000.0, customer);
    }

    @Test
    public void testDeposit() {
        savings.deposit(500.0);
        assertEquals(1500.0, savings.getBalance(), 0.001);
    }

    @Test
    public void testWithdraw() {
        assertTrue(savings.withdraw(200.0));
        assertEquals(800.0, savings.getBalance(), 0.001);
    }

    @Test
    public void testWithdrawInsufficientFunds() {
        assertFalse(savings.withdraw(5000.0));
        assertEquals(1000.0, savings.getBalance(), 0.001);
    }

    @Test
    public void testDailyWithdrawalLimit() {
        // Daily limit is 5000, balance is 1000 — should fail at 4000
        assertTrue(savings.withdraw(800.0));
        assertFalse(savings.withdraw(800.0)); // total would exceed limit but balance insufficient
    }

    @Test
    public void testValidatePin() {
        assertTrue(customer.validatePin(1234));
        assertFalse(customer.validatePin(9999));
    }

    @Test
    public void testAccountLockAfter3FailedAttempts() {
        customer.incrementFailedAttempts();
        customer.incrementFailedAttempts();
        assertFalse(customer.isLocked());
        customer.incrementFailedAttempts();
        assertTrue(customer.isLocked());
    }

    @Test
    public void testMultipleAccounts() {
        savings.deposit(200.0);
        current.deposit(3000.0);
        assertEquals(1200.0, savings.getBalance(), 0.001);
        assertEquals(8000.0, current.getBalance(), 0.001);
    }
}

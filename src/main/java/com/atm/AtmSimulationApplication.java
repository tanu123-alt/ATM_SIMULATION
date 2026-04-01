package com.atm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Autowired;

@SpringBootApplication
public class AtmSimulationApplication {

    @Autowired private CustomerRepository customerRepository;
    @Autowired private AccountRepository accountRepository;

    public static void main(String[] args) {
        SpringApplication.run(AtmSimulationApplication.class, args);
    }

    @Bean
    public CommandLineRunner loadData() {
        return args -> {
            if (customerRepository.count() == 0) {
                // Customer 1: Rahul Sharma - has SAVINGS + CURRENT
                Customer c1 = new Customer("CUST001", "Rahul Sharma", 1234);
                customerRepository.save(c1);
                accountRepository.save(new Account("1001", Account.AccountType.SAVINGS, 25000.0, 50000.0, c1));
                accountRepository.save(new Account("1002", Account.AccountType.CURRENT, 150000.0, 200000.0, c1));

                // Customer 2: Priya Patel - has SAVINGS only
                Customer c2 = new Customer("CUST002", "Priya Patel", 5678);
                customerRepository.save(c2);
                accountRepository.save(new Account("2001", Account.AccountType.SAVINGS, 18500.0, 25000.0, c2));

                System.out.println("✅ Seeded: ACCT 1001 (PIN 1234) + ACCT 2001 (PIN 5678) [INR]");
            }
        };
    }
}

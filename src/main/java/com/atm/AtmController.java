package com.atm;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/atm")
public class AtmController {

    @Autowired private CustomerRepository customerRepository;
    @Autowired private AccountRepository accountRepository;
    @Autowired private TransactionRepository transactionRepository;

    // ─── LOGIN ────────────────────────────────────────────────────────────────
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> payload) {
        String accountNumber = payload.get("accountNumber");
        int pin = Integer.parseInt(payload.get("pin"));
        Optional<Account> accOpt = accountRepository.findById(accountNumber);
        Map<String, Object> res = new HashMap<>();

        if (accOpt.isEmpty()) {
            res.put("success", false); res.put("message", "Account not found."); return ResponseEntity.ok(res);
        }
        
        Account account = accOpt.get();
        Customer customer = account.getCustomer();

        if (customer.isLocked()) {
            res.put("success", false); res.put("message", "Account LOCKED. Contact bank."); return ResponseEntity.ok(res);
        }
        if (!customer.validatePin(pin)) {
            customer.incrementFailedAttempts();
            customerRepository.save(customer);
            int remaining = 3 - customer.getFailedAttempts();
            res.put("success", false);
            res.put("message", customer.isLocked() ? "Account LOCKED after 3 failed attempts." : "Wrong PIN. " + remaining + " attempt(s) left.");
            return ResponseEntity.ok(res);
        }
        // Success
        customer.resetFailedAttempts();
        customerRepository.save(customer);
        List<Account> accounts = accountRepository.findByCustomer(customer);
        List<Map<String, Object>> accountList = accounts.stream().map(a -> {
            Map<String, Object> m = new HashMap<>();
            m.put("accountNumber", a.getAccountNumber());
            m.put("accountType", a.getAccountType().name());
            m.put("balance", a.getBalance());
            return m;
        }).collect(Collectors.toList());

        res.put("success", true);
        res.put("customerId", customer.getCustomerId());
        res.put("customerName", customer.getFullName());
        res.put("accounts", accountList);
        return ResponseEntity.ok(res);
    }

    // ─── BALANCE ──────────────────────────────────────────────────────────────
    @GetMapping("/balance")
    public ResponseEntity<Map<String, Object>> balance(@RequestParam String accountNumber) {
        Optional<Account> accOpt = accountRepository.findById(accountNumber);
        Map<String, Object> res = new HashMap<>();
        if (accOpt.isEmpty()) { res.put("error", "Account not found"); return ResponseEntity.ok(res); }
        Account acc = accOpt.get();
        res.put("balance", acc.getBalance());
        res.put("dailyWithdrawalTotal", acc.getDailyWithdrawalTotal());
        res.put("dailyWithdrawalLimit", acc.getDailyWithdrawalLimit());
        return ResponseEntity.ok(res);
    }

    // ─── DEPOSIT ──────────────────────────────────────────────────────────────
    @PostMapping("/deposit")
    public ResponseEntity<Map<String, Object>> deposit(@RequestBody Map<String, String> payload) {
        Map<String, Object> res = new HashMap<>();
        Optional<Account> accOpt = accountRepository.findById(payload.get("accountNumber"));
        if (accOpt.isEmpty()) { res.put("success", false); res.put("message", "Account not found"); return ResponseEntity.ok(res); }
        Account acc = accOpt.get();
        double amount = Double.parseDouble(payload.get("amount"));
        if (amount <= 0) { res.put("success", false); res.put("message", "Invalid amount."); return ResponseEntity.ok(res); }
        acc.deposit(amount);
        accountRepository.save(acc);
        Transaction tx = new Transaction(Transaction.TransactionType.DEPOSIT, amount, acc.getBalance(), "Cash Deposit", acc);
        transactionRepository.save(tx);
        res.put("success", true);
        res.put("message", "Deposit of ₹" + String.format("%.2f", amount) + " successful.");
        res.put("balance", acc.getBalance());
        res.put("txId", tx.getId());
        res.put("timestamp", tx.getTimestamp().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")));
        return ResponseEntity.ok(res);
    }

    // ─── WITHDRAW ─────────────────────────────────────────────────────────────
    @PostMapping("/withdraw")
    public ResponseEntity<Map<String, Object>> withdraw(@RequestBody Map<String, String> payload) {
        Map<String, Object> res = new HashMap<>();
        Optional<Account> accOpt = accountRepository.findById(payload.get("accountNumber"));
        if (accOpt.isEmpty()) { res.put("success", false); res.put("message", "Account not found"); return ResponseEntity.ok(res); }
        Account acc = accOpt.get();
        double amount = Double.parseDouble(payload.get("amount"));
        double remaining = acc.getDailyWithdrawalLimit() - acc.getDailyWithdrawalTotal();
        if (!acc.canWithdraw(amount)) {
            String msg = acc.getBalance() < amount ? "Insufficient funds." :
                    "Daily limit exceeded. Remaining today: ₹" + String.format("%.2f", remaining);
            res.put("success", false); res.put("message", msg); return ResponseEntity.ok(res);
        }
        acc.withdraw(amount);
        accountRepository.save(acc);
        Transaction tx = new Transaction(Transaction.TransactionType.WITHDRAWAL, amount, acc.getBalance(), "Cash Withdrawal", acc);
        transactionRepository.save(tx);
        res.put("success", true);
        res.put("message", "Withdrawal of ₹" + String.format("%.2f", amount) + " successful.");
        res.put("balance", acc.getBalance());
        res.put("txId", tx.getId());
        res.put("timestamp", tx.getTimestamp().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")));
        return ResponseEntity.ok(res);
    }

    // ─── CHANGE PIN ───────────────────────────────────────────────────────────
    @PostMapping("/change-pin")
    public ResponseEntity<Map<String, Object>> changePin(@RequestBody Map<String, String> payload) {
        Map<String, Object> res = new HashMap<>();
        Optional<Customer> custOpt = customerRepository.findByCustomerId(payload.get("customerId"));
        if (custOpt.isEmpty()) { res.put("success", false); res.put("message", "Customer not found"); return ResponseEntity.ok(res); }
        Customer customer = custOpt.get();
        int oldPin = Integer.parseInt(payload.get("oldPin"));
        int newPin = Integer.parseInt(payload.get("newPin"));
        if (!customer.validatePin(oldPin)) { res.put("success", false); res.put("message", "Current PIN incorrect."); return ResponseEntity.ok(res); }
        if (String.valueOf(newPin).length() < 4) { res.put("success", false); res.put("message", "PIN must be at least 4 digits."); return ResponseEntity.ok(res); }
        customer.setPin(newPin);
        customerRepository.save(customer);
        res.put("success", true);
        res.put("message", "PIN changed successfully.");
        return ResponseEntity.ok(res);
    }

    // ─── TRANSACTION HISTORY ──────────────────────────────────────────────────
    @GetMapping("/transactions")
    public ResponseEntity<Map<String, Object>> transactions(@RequestParam String accountNumber) {
        Map<String, Object> res = new HashMap<>();
        Optional<Account> accOpt = accountRepository.findById(accountNumber);
        if (accOpt.isEmpty()) { res.put("error", "Account not found"); return ResponseEntity.ok(res); }
        List<Transaction> txList = transactionRepository.findByAccountOrderByTimestampDesc(accOpt.get());
        List<Map<String, Object>> txData = txList.stream().map(tx -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", tx.getId());
            m.put("type", tx.getType().name());
            m.put("amount", tx.getAmount());
            m.put("balanceAfter", tx.getBalanceAfter());
            m.put("description", tx.getDescription());
            m.put("timestamp", tx.getTimestamp().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")));
            return m;
        }).collect(Collectors.toList());
        res.put("transactions", txData);
        return ResponseEntity.ok(res);
    }

    // ─── RECEIPT (download as text file) ─────────────────────────────────────
    @GetMapping("/receipt")
    public ResponseEntity<String> receipt(@RequestParam Long txId) {
        Optional<Transaction> txOpt = transactionRepository.findById(txId);
        if (txOpt.isEmpty()) return ResponseEntity.notFound().build();
        Transaction tx = txOpt.get();
        Account acc = tx.getAccount();
        String receipt = "══════════════════════════════════\n" +
                "         G-BANK ATM RECEIPT        \n" +
                "══════════════════════════════════\n" +
                "Transaction ID : #" + tx.getId() + "\n" +
                "Date & Time    : " + tx.getTimestamp().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")) + "\n" +
                "Account No.    : " + acc.getAccountNumber() + "\n" +
                "Account Type   : " + acc.getAccountType() + "\n" +
                "Type           : " + tx.getType() + "\n" +
                "Amount         : ₹" + String.format("%.2f", tx.getAmount()) + "\n" +
                "Balance After  : ₹" + String.format("%.2f", tx.getBalanceAfter()) + "\n" +
                "══════════════════════════════════\n" +
                "       Thank you for banking!      \n" +
                "══════════════════════════════════\n";
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"receipt_" + txId + ".txt\"")
                .header("Content-Type", "text/plain;charset=UTF-8")
                .body(receipt);
    }
}

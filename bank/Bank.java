package bank;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class Bank {
    // Потокобезопасные коллекции и атомарный счётчик из java.util.concurrent
    private final Map<Integer, Account> accounts = new ConcurrentHashMap<>();
    private final Queue<Transaction> transactionLog = new ConcurrentLinkedQueue<>();
    private final AtomicInteger txIdGenerator = new AtomicInteger(1);

    public Account createAccount(int id, long initialBalance) {
        Account account = new Account(id, initialBalance);
        if (accounts.putIfAbsent(id, account) != null) {
            throw new IllegalArgumentException("Счёт с ID " + id + " уже существует");
        }
        return account;
    }

    public Account getAccount(int id) {
        Account account = accounts.get(id);
        if (account == null) {
            throw new IllegalArgumentException("Счёт #" + id + " не найден");
        }
        return account;
    }

    public void deposit(int accountId, long amount) {
        Account account = getAccount(accountId);
        account.deposit(amount);
        log(OperationType.DEPOSIT, null, accountId, amount, true, "Успешное пополнение");
    }

    public void withdraw(int accountId, long amount) throws InsufficientFundsException {
        Account account = getAccount(accountId);
        try {
            account.withdraw(amount);
            log(OperationType.WITHDRAW, accountId, null, amount, true, "Успешное снятие");
        } catch (InsufficientFundsException e) {
            log(OperationType.WITHDRAW, accountId, null, amount, false, e.getMessage());
            throw e;
        }
    }

    public void transfer(int fromId, int toId, long amount) throws InsufficientFundsException {
        if (fromId == toId) {
            return; // Перевод самому себе пропускаем
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма перевода должна быть положительной");
        }

        Account from = getAccount(fromId);
        Account to = getAccount(toId);

        Account firstLock = (from.getId() < to.getId()) ? from : to;
        Account secondLock = (from.getId() < to.getId()) ? to : from;

        synchronized (firstLock) {
            synchronized (secondLock) {
                if (from.getBalance() < amount) {
                    String reason = "Недостаточно средств (баланс: " + from.getBalance() + ")";
                    log(OperationType.TRANSFER, fromId, toId, amount, false, reason);
                    throw new InsufficientFundsException(reason);
                }
                from.withdraw(amount);
                to.deposit(amount);
                log(OperationType.TRANSFER, fromId, toId, amount, true, "Перевод выполнен");
            }
        }
    }

    private void log(OperationType type, Integer fromId, Integer toId, long amount, boolean success, String msg) {
        Transaction tx = new Transaction(
                txIdGenerator.getAndIncrement(),
                LocalDateTime.now(),
                type,
                fromId,
                toId,
                amount,
                success,
                msg
        );
        transactionLog.add(tx);
    }

    // Подсчёт общей суммы через Stream API
    public long getTotalBalance() {
        return accounts.values().stream()
                .mapToLong(Account::getBalance)
                .sum();
    }

    public boolean hasNegativeBalances() {
        return accounts.values().stream()
                .anyMatch(acc -> acc.getBalance() < 0);
    }

    public List<Transaction> getTransactionLog() {
        return new ArrayList<>(transactionLog);
    }

    public void printAccountsSummary() {
        accounts.values().forEach(acc ->
                System.out.printf("Счёт #%d: баланс = %d%n", acc.getId(), acc.getBalance())
        );
    }
}

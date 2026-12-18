package bank;

public class Account {
    private final int id;
    private long balance;

    public Account(int id, long initialBalance) {
        if (initialBalance < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        this.id = id;
        this.balance = initialBalance;
    }

    public int getId() {
        return id;
    }

    // Синхронизируем по монитору самого объекта Account (Лекция 9)
    public synchronized long getBalance() {
        return balance;
    }

    public synchronized void deposit(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма пополнения должна быть больше нуля");
        }
        balance += amount;
    }

    public synchronized void withdraw(long amount) throws InsufficientFundsException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма снятия должна быть больше нуля");
        }
        if (balance < amount) {
            throw new InsufficientFundsException("Недостаточно средств на счёте #" + id);
        }
        balance -= amount;
    }
}

package bank;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        Bank bank = new Bank();

        int accountsCount = 10;
        long initialBalance = 10_000L;

        for (int i = 1; i <= accountsCount; i++) {
            bank.createAccount(i, initialBalance);
        }

        System.out.println("=== Начальное состояние банка ===");
        bank.printAccountsSummary();
        long initialTotal = bank.getTotalBalance();
        System.out.println("Общая сумма в банке: " + initialTotal);

        System.out.println("\n=== Проверка одиночных операций ===");
        bank.deposit(1, 2_000L);
        try {
            bank.withdraw(1, 2_000L);
            bank.withdraw(2, 50_000L);
        } catch (InsufficientFundsException e) {
            System.out.println("Ожидаемо поймали исключение: " + e.getMessage());
        }

        int transfersCount = 5_000;
        int threadsCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadsCount);
        List<Future<?>> futures = new ArrayList<>();
        Random random = new Random();

        for (int i = 0; i < transfersCount; i++) {
            int fromId = random.nextInt(accountsCount) + 1;
            int toId = random.nextInt(accountsCount) + 1;
            long amount = random.nextInt(1_500) + 1;

            Future<?> future = executor.submit(() -> {
                try {
                    bank.transfer(fromId, toId, amount);
                } catch (InsufficientFundsException ignored) {
                                    }
            });
            futures.add(future);
        }

        for (Future<?> f : futures) {
            f.get();
        }
        executor.shutdown();

        System.out.println("\n=== Итоговое состояние банка после " + transfersCount + " переводов ===");
        bank.printAccountsSummary();

        long finalTotal = bank.getTotalBalance();
        System.out.println("Общая сумма до переводов:    " + initialTotal);
        System.out.println("Общая сумма после переводов: " + finalTotal);
        System.out.println("Баланс сохранён: " + (initialTotal == finalTotal));
        System.out.println("Есть отрицательные балансы: " + bank.hasNegativeBalances());

        List<Transaction> logs = bank.getTransactionLog();
        long successCount = logs.stream().filter(Transaction::success).count();
        System.out.printf("\nВсего записей в журнале: %d (успешных: %d, отклонённых: %d)%n",
                logs.size(), successCount, logs.size() - successCount);

        System.out.println("\n=== Последние 10 транзакций ===");
        logs.stream()
                .skip(Math.max(0, logs.size() - 10))
                .forEach(System.out::println);
    }
}
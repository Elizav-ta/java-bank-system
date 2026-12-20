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

        // 1. Создаём счета с начальным балансом
        for (int i = 1; i <= accountsCount; i++) {
            bank.createAccount(i, initialBalance);
        }

        System.out.println("=== Начальное состояние банка ===");
        bank.printAccountsSummary();
        long initialTotal = bank.getTotalBalance();
        System.out.println("Общая сумма в банке: " + initialTotal);

        // 2. Проверяем пополнение, снятие и запрет отрицательного баланса
        System.out.println("\n=== Проверка одиночных операций ===");
        bank.deposit(1, 2_000L);
        try {
            bank.withdraw(1, 2_000L);
            // Попытка снять больше, чем есть на счёте
            bank.withdraw(2, 50_000L);
        } catch (InsufficientFundsException e) {
            System.out.println("Ожидаемо поймали исключение: " + e.getMessage());
        }

        // 3. Запускаем 5000 случайных переводов в 10 потоках (ExecutorService, Лекция 9)
        int transfersCount = 5_000;
        int threadsCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadsCount);
        List<Future<?>> futures = new ArrayList<>();
        Random random = new Random();

        for (int i = 0; i < transfersCount; i++) {
            int fromId = random.nextInt(accountsCount) + 1;
            int toId = random.nextInt(accountsCount) + 1;
            long amount = random.nextInt(1_500) + 1;

            // Передаём задачу в пул через лямбду (Лекция 10)
            Future<?> future = executor.submit(() -> {
                try {
                    bank.transfer(fromId, toId, amount);
                } catch (InsufficientFundsException ignored) {
                    // В многопоточном тесте отказ из-за нехватки денег — штатная ситуация,
                    // она уже записана в журнал транзакций со статусом FAIL
                }
            });
            futures.add(future);
        }

        // Ждём завершения всех задач через Future.get() (Лекция 9)
        for (Future<?> f : futures) {
            f.get();
        }
        executor.shutdown();

        // 4. Проверяем инварианты после всех переводов
        System.out.println("\n=== Итоговое состояние банка после " + transfersCount + " переводов ===");
        bank.printAccountsSummary();

        long finalTotal = bank.getTotalBalance();
        System.out.println("Общая сумма до переводов:    " + initialTotal);
        System.out.println("Общая сумма после переводов: " + finalTotal);
        System.out.println("Баланс сохранён: " + (initialTotal == finalTotal));
        System.out.println("Есть отрицательные балансы: " + bank.hasNegativeBalances());

        // 5. Выводим статистику и последние 10 записей журнала транзакций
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
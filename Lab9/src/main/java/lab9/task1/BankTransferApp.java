package lab9.task1;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

public class BankTransferApp {
    public static void main(String[] args) throws InterruptedException {
        final int ACCOUNTS_COUNT = 100;
        final int THREADS_COUNT = 5000;
        final int FORK_JOIN_TRANSFERS = 100_000;
        final int MAX_INITIAL_BALANCE = 10_000;
        final int MAX_TRANSFER_AMOUNT = 500;

        Bank bank = new Bank();
        List<Account> accounts = new ArrayList<>(ACCOUNTS_COUNT);
        Random random = new Random();
        // створення рахунків з випадковим балансом
        for (int i = 0; i < ACCOUNTS_COUNT; i++) {
            accounts.add(new Account(i, random.nextInt(MAX_INITIAL_BALANCE) + 100));
        }
        // підрахунок загальної суми до переказів (Fork/Join, див. Bank.getTotalBalance)
        long initialTotal = bank.getTotalBalance(accounts);
        System.out.println("Загальна сума в банку до переказів: " + initialTotal);

        // Етап 1: тисячі одночасних переказів через пул потоків ExecutorService
        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors() * 2);
        for (int i = 0; i < THREADS_COUNT; i++) {
            executor.submit(() -> {
                Account from = accounts.get(random.nextInt(ACCOUNTS_COUNT));
                Account to = accounts.get(random.nextInt(ACCOUNTS_COUNT));
                int amount = random.nextInt(MAX_TRANSFER_AMOUNT) + 1;
                bank.transfer(from, to, amount);
            });
        }
        executor.shutdown();
        if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
            System.err.println("Час очікування завершення потоків вичерпано!");
        }
        long afterExecutor = bank.getTotalBalance(accounts);
        System.out.println("[ExecutorService] " + THREADS_COUNT + " переказів, сума після: " + afterExecutor
                + ", збігається: " + (initialTotal == afterExecutor));

        //Етап 2: перекази через фреймворк Fork/Join
        try (ForkJoinPool forkJoinPool = new ForkJoinPool()) {
            long start = System.nanoTime();
            forkJoinPool.invoke(new TransferTask(bank, accounts, FORK_JOIN_TRANSFERS, MAX_TRANSFER_AMOUNT));
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            System.out.println("[Fork/Join] " + FORK_JOIN_TRANSFERS + " переказів за " + elapsedMs
                    + " мс (паралелізм пулу: " + forkJoinPool.getParallelism()
                    + ", вкрадених задач: " + forkJoinPool.getStealCount() + ")");
        }

        // перевірка підсумкового балансу
        long finalTotal = bank.getTotalBalance(accounts);
        System.out.println("Загальна сума в банку після всіх переказів: " + finalTotal);
        System.out.println("Суми збігаються: " + (initialTotal == finalTotal));
    }
}

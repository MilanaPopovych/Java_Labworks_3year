import lab9.task1.Account;
import lab9.task1.Bank;
import lab9.task1.TransferTask;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BankTest {

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS) // гарантія відсутності deadlock
    void testTransfersInThousandsOfThreadsPreserveTotalBalance() throws InterruptedException {
        int accountsCount = 100;
        int threadsCount = 5000;
        Bank bank = new Bank();
        List<Account> accounts = new ArrayList<>();
        Random random = new Random(1);
        for (int i = 0; i < accountsCount; i++) {
            accounts.add(new Account(i, random.nextInt(5000) + 500));
        }
        long expectedTotal = bank.getTotalBalance(accounts);

        CountDownLatch startSignal = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>(threadsCount);
        for (int i = 0; i < threadsCount; i++) {
            Thread thread = new Thread(() -> {
                try {
                    startSignal.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                Account from = accounts.get(random.nextInt(accountsCount));
                Account to = accounts.get(random.nextInt(accountsCount));
                bank.transfer(from, to, random.nextInt(1000) + 1);
            });
            threads.add(thread);
            thread.start();
        }
        startSignal.countDown();
        for (Thread thread : threads) {
            thread.join();
        }

        assertEquals(expectedTotal, bank.getTotalBalance(accounts), "Загальна сума коштів у банку змінилася!");
        for (Account acc : accounts) {
            assertTrue(acc.getBalance() >= 0, "Баланс рахунку " + acc.getId() + " став від'ємним!");
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS) // гарантія відсутності deadlock
    void testConcurrentTransfersPreserveTotalBalance() throws InterruptedException {
        int accountsCount = 200;
        int transfersCount = 10_000;
        Bank bank = new Bank();
        List<Account> accounts = new ArrayList<>();
        Random random = new Random(42);

        for (int i = 0; i < accountsCount; i++) {
            accounts.add(new Account(i, random.nextInt(5000) + 500));
        }

        long expectedTotal = bank.getTotalBalance(accounts);

        ExecutorService pool = Executors.newFixedThreadPool(16);
        for (int i = 0; i < transfersCount; i++) {
            pool.submit(() -> {
                Account from = accounts.get(random.nextInt(accountsCount));
                Account to = accounts.get(random.nextInt(accountsCount));
                int amount = random.nextInt(1000) + 1;
                bank.transfer(from, to, amount);
            });
        }

        pool.shutdown();
        assertTrue(pool.awaitTermination(8, TimeUnit.SECONDS));

        long actualTotal = bank.getTotalBalance(accounts);
        assertEquals(expectedTotal, actualTotal, "Загальна сума коштів у банку змінилася!");

        for (Account acc : accounts) {
            assertTrue(acc.getBalance() >= 0, "Баланс рахунку " + acc.getId() + " став від'ємним!");
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void testForkJoinTransfersPreserveTotalBalance() {
        Bank bank = new Bank();
        List<Account> accounts = new ArrayList<>();
        Random random = new Random(7);
        long sequentialTotal = 0;
        for (int i = 0; i < 300; i++) {
            int balance = random.nextInt(5000) + 500;
            accounts.add(new Account(i, balance));
            sequentialTotal += balance;
        }
        // паралельний підрахунок Fork/Join має збігатися з послідовним
        assertEquals(sequentialTotal, bank.getTotalBalance(accounts));

        try (ForkJoinPool pool = new ForkJoinPool(8)) {
            pool.invoke(new TransferTask(bank, accounts, 50_000, 1000));
        }

        assertEquals(sequentialTotal, bank.getTotalBalance(accounts), "Загальна сума змінилася після Fork/Join переказів!");
        for (Account acc : accounts) {
            assertTrue(acc.getBalance() >= 0, "Баланс рахунку " + acc.getId() + " став від'ємним!");
        }
    }

    @Test
    void testTotalBalanceOfEmptyList() {
        assertEquals(0, new Bank().getTotalBalance(List.of()));
    }

    @Test
    void testTransferRejectsNullAccounts() {
        Bank bank = new Bank();
        Account acc = new Account(1, 100);
        assertThrows(NullPointerException.class, () -> bank.transfer(null, acc, 10));
        assertThrows(NullPointerException.class, () -> bank.transfer(acc, null, 10));
    }

    @Test
    void testTransferRejectsNonPositiveAmount() {
        Bank bank = new Bank();
        Account a = new Account(1, 100);
        Account b = new Account(2, 100);
        assertThrows(IllegalArgumentException.class, () -> bank.transfer(a, b, 0));
        assertThrows(IllegalArgumentException.class, () -> bank.transfer(a, b, -5));
        assertEquals(100, a.getBalance());
        assertEquals(100, b.getBalance());
    }
}
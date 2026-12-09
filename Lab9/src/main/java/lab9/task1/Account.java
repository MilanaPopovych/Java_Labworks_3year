package lab9.task1;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Account {
    private final int id;
    private int balance;
    private final Lock lock = new ReentrantLock();

    public Account(int id, int initialBalance) {
        if (initialBalance < 0) {
            throw new IllegalArgumentException("Початковий баланс не може бути від'ємним");
        }
        this.id = id;
        this.balance = initialBalance;
    }
    public int getId() {
        return id;
    }
    public int getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    void lock() {
        lock.lock();
    }

    void unlock() {
        lock.unlock();
    }
    void withdraw(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Сума зняття не може бути від'ємною");
        }
        if (balance < amount) {
            throw new IllegalStateException("Недостатньо коштів на рахунку " + id);
        }
        balance -= amount;
    }
    void deposit(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Сума поповнення не може бути від'ємною");
        }
        balance += amount;
    }
}

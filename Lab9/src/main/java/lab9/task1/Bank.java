package lab9.task1;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;

public class Bank {

    public void transfer(Account from, Account to, int amount) {
        Objects.requireNonNull(from, "Рахунок відправника не може бути null");
        Objects.requireNonNull(to, "Рахунок отримувача не може бути null");
        if (amount <= 0) {
            throw new IllegalArgumentException("Сума переказу має бути додатною: " + amount);
        }
        // переказ на той самий рахунок не змінює балансу - нічого не робимо
        if (from.getId() == to.getId()) {
            return;
        }
        // захоплення блокувань у порядку зростання ID для уникнення deadlock
        Account first = from.getId() < to.getId() ? from : to;
        Account second = from.getId() < to.getId() ? to : from;

        first.lock();
        try {
            second.lock();
            try {
                if (from.getBalance() >= amount) {
                    from.withdraw(amount);
                    to.deposit(amount);
                }
            } finally {
                second.unlock();
            }
        } finally {
            first.unlock();
        }
    }

    /** Паралельний підрахунок загальної суми через фреймворк Fork/Join. */
    public long getTotalBalance(List<Account> accounts) {
        Objects.requireNonNull(accounts, "Список рахунків не може бути null");
        return ForkJoinPool.commonPool().invoke(new TotalBalanceTask(accounts, 0, accounts.size()));
    }
}

package lab9.task1;

import java.util.List;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Fork/Join-задача, що виконує transfersCount випадкових переказів між рахунками.
 * Великий обсяг переказів рекурсивно ділиться на дві підзадачі (invokeAll),
 * доки кількість переказів у підзадачі не стане меншою за поріг.
 */
public class TransferTask extends RecursiveAction {
    static final int THRESHOLD = 100;

    private final Bank bank;
    private final List<Account> accounts;
    private final int transfersCount;
    private final int maxAmount;

    public TransferTask(Bank bank, List<Account> accounts, int transfersCount, int maxAmount) {
        if (accounts.isEmpty()) {
            throw new IllegalArgumentException("Список рахунків не може бути порожнім");
        }
        if (maxAmount <= 0) {
            throw new IllegalArgumentException("Максимальна сума переказу має бути додатною");
        }
        this.bank = bank;
        this.accounts = accounts;
        this.transfersCount = transfersCount;
        this.maxAmount = maxAmount;
    }

    @Override
    protected void compute() {
        if (transfersCount <= THRESHOLD) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < transfersCount; i++) {
                Account from = accounts.get(random.nextInt(accounts.size()));
                Account to = accounts.get(random.nextInt(accounts.size()));
                bank.transfer(from, to, random.nextInt(maxAmount) + 1);
            }
            return;
        }
        int half = transfersCount / 2;
        invokeAll(
                new TransferTask(bank, accounts, half, maxAmount),
                new TransferTask(bank, accounts, transfersCount - half, maxAmount)
        );
    }
}

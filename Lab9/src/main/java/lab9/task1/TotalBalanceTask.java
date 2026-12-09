package lab9.task1;

import java.util.List;
import java.util.concurrent.RecursiveTask;

class TotalBalanceTask extends RecursiveTask<Long> {
    static final int THRESHOLD = 16;

    private final List<Account> accounts;
    private final int start;
    private final int end;

    TotalBalanceTask(List<Account> accounts, int start, int end) {
        this.accounts = accounts;
        this.start = start;
        this.end = end;
    }

    @Override
    protected Long compute() {
        if (end - start <= THRESHOLD) {
            long sum = 0;
            for (int i = start; i < end; i++) {
                sum += accounts.get(i).getBalance(); // getBalance() сам захоплює блокування рахунку
            }
            return sum;
        }
        int mid = (start + end) >>> 1;
        TotalBalanceTask left = new TotalBalanceTask(accounts, start, mid);
        TotalBalanceTask right = new TotalBalanceTask(accounts, mid, end);
        left.fork();
        long rightSum = right.compute();
        return left.join() + rightSum;
    }
}

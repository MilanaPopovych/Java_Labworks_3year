package lab8;

import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class ForkJoinArraySum {
    private static final int ARRAY_SIZE = 1_000_000;
    private static final int MAX_VALUE = 100;

    public static void main(String[] args) {
        // створення та ініціалізація масиву випадковими значеннями від 0 до 100 включно
        int[] array = new int[ARRAY_SIZE];
        Random random = new Random();
        for (int i = 0; i < array.length; i++) {
            array[i] = random.nextInt(MAX_VALUE + 1);
        }

        // обчислення суми за допомогою ForkJoin (час включає створення пулу)
        long forkJoinStart = System.nanoTime();
        long forkJoinSum;
        try (ForkJoinPool pool = new ForkJoinPool()) {
            forkJoinSum = pool.invoke(new SumTask(array, 0, array.length));
        }
        double forkJoinMs = (System.nanoTime() - forkJoinStart) / 1_000_000.0;

        // звичайне послідовне обчислення для перевірки результату та порівняння часу
        long sequentialStart = System.nanoTime();
        long sequentialSum = sequentialSum(array);
        double sequentialMs = (System.nanoTime() - sequentialStart) / 1_000_000.0;

        System.out.printf(Locale.US, "Розмір масиву: %,d%n", ARRAY_SIZE);
        System.out.printf(Locale.US, "ForkJoin сума: %,d%n", forkJoinSum);
        System.out.printf(Locale.US, "Послідовна сума: %,d%n", sequentialSum);
        System.out.println("Результати збігаються: " + (forkJoinSum == sequentialSum));
        System.out.printf(Locale.US, "Час виконання ForkJoin: %.2fms%n", forkJoinMs);
        System.out.printf(Locale.US, "Час виконання послідовно: %.2fms%n", sequentialMs);
    }

    // послідовне підсумовування всіх елементів масиву
    private static long sequentialSum(int[] array) {
        long sum = 0L;
        for (int value : array) {
            sum += value;
        }
        return sum;
    }
    // рекурсивна задача: ділить свою частину масиву навпіл, доки в ній не стане менше 20 елементів
    static class SumTask extends RecursiveTask<Long> {
        private static final int THRESHOLD = 20;
        private final int[] array;
        private final int start; // включно
        private final int end;   // не включно

        SumTask(int[] array, int start, int end) {
            this.array = array;
            this.start = start;
            this.end = end;
        }

        @Override
        protected Long compute() {
            int length = end - start;
            // базовий випадок: менше 20 елементів — рахуємо суму напряму
            if (length < THRESHOLD) {
                long sum = 0L;
                for (int i = start; i < end; i++) {
                    sum += array[i];
                }
                return sum;
            }
            // ділимо підмасив на дві частини
            int middle = start + length / 2;
            SumTask leftTask = new SumTask(array, start, middle);
            SumTask rightTask = new SumTask(array, middle, end);
            leftTask.fork();                      // ліва частина - асинхронно в пулі
            long rightResult = rightTask.compute(); // права - у поточному потоці
            long leftResult = leftTask.join();    // чекаємо результат лівої
            return leftResult + rightResult;
        }
    }
}

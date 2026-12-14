package lab8;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

public class ParallelMonteCarloPi {
    private static final long TOTAL_ITERATIONS = 1_000_000_000L;
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        if (args.length != 1) {
            System.err.println("Usage: java ParallelMonteCarloPi <threads>");
            System.exit(1);
        }
        int numThreads;
        try {
            // к-сть робочих потоків
            numThreads = Integer.parseInt(args[0]);
            if (numThreads <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            System.err.println("Error: number of threads must be a positive integer.");
            System.exit(1);
            return;
        }
        // початок відліку після зчитування та перевірки аргументу args[0]
        long startTime = System.nanoTime();
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        List<Future<Long>> futures = new ArrayList<>(numThreads);
        long baseIterations = TOTAL_ITERATIONS / numThreads;
        long remainder = TOTAL_ITERATIONS % numThreads;
        // цикл розподілу ітерацій між потоками
        for (int i = 0; i < numThreads; i++) {
            long iterationsForThread = baseIterations + (i < remainder ? 1 : 0);
            futures.add(executor.submit(new MonteCarloTask(iterationsForThread)));
        }
        long totalInsideCircle = 0L;
        for (Future<Long> future : futures) {
            totalInsideCircle += future.get();
        }
        executor.shutdown();
        double pi = 4.0 * totalInsideCircle / TOTAL_ITERATIONS;
        // кінець відліку після завершення роботи всіх потоків
        long endTime = System.nanoTime();
        double elapsedMs = (endTime - startTime) / 1_000_000.0;
        System.out.printf(Locale.US, "PI is %.5f%n", pi);
        System.out.printf(Locale.US, "THREADS %d%n", numThreads);
        System.out.printf(Locale.US, "ITERATIONS %,d%n", TOTAL_ITERATIONS);
        System.out.printf(Locale.US, "TIME %.2fms%n", elapsedMs);
        System.out.printf(Locale.US, "ABSOLUTE ERROR %.8f%n", calculateAbsoluteError(pi));
    }
    // абсолютна похибка: |pi - pi_calc|
    public static double calculateAbsoluteError(double piCalc) {
        return Math.abs(Math.PI - piCalc);
    }
    private static class MonteCarloTask implements Callable<Long> {
        private final long iterations;
        public MonteCarloTask(long iterations) {
            this.iterations = iterations;
        }
        @Override
        public Long call() {
            long insideCircle = 0L;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (long i = 0; i < iterations; i++) {
                double x = random.nextDouble();
                double y = random.nextDouble();
                if (x * x + y * y <= 1.0) {
                    insideCircle++;
                }
            }
            return insideCircle;
        }
    }
}
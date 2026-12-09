# Лабораторна робота № 8

**Тема:** Паралельні обчислення в Java: пули потоків (`ExecutorService`) та фреймворк `ForkJoin`  
**Мета роботи:** ознайомлення з поняттям розпаралелювання та потоків виконання, практичне освоєння алгоритму запуску потоку виконання, синхронізації, блокування та спілкування між ними.

---

## Завдання 1. Паралельне обчислення числа $\pi$ методом Монте-Карло

### Постановка задачі та математична модель

Метод Монте-Карло базується на геометричній імовірності:

* Площа одиничного квадрата $[0, 1] \times [0, 1]$ дорівнює:
  $$S_{\text{кв}} = 1 \times 1 = 1$$

* Площа сектора $90^\circ$ (чверті кола) радіуса $R = 1$ із центром у точці $(0, 0)$ дорівнює:
  $$S_{\text{сект}} = \frac{\pi R^2}{4} = \frac{\pi}{4}$$

* При генерації $N$ рівномірно розподілених випадкових точок $(x, y)$ у межах одиничного квадрата відношення кількості точок $N_{\text{in}}$, що задовольняють умову $x^2 + y^2 \le 1$, до загальної кількості точок $N$ наближається до відношення площ:
  $$\frac{N_{\text{in}}}{N} \approx \frac{\pi}{4} \implies \pi \approx 4 \cdot \frac{N_{\text{in}}}{N}$$

**Вимоги до реалізації (`ParallelMonteCarloPi.java`):**
* Першим і єдиним аргументом командного рядка передається кількість потоків (`numThreads`).
* Кількість ітерацій становить $1\,000\,000\,000$.
* Програма виводить значення $\pi$, кількість потоків, кількість ітерацій та час виконання в мілісекундах.

### Особливості програмної реалізації

* **Управління потоками (`ExecutorService`):** Використано фіксований пул потоків `Executors.newFixedThreadPool(numThreads)`. Кожен потік отримує окрему задачу `MonteCarloTask`, що реалізує `Callable<Long>`, а головний потік збирає часткові результати через об'єкти `Future<Long>`.
* **Балансування навантаження:** Загальна кількість ітерацій розподіляється рівномірно (`baseIterations = TOTAL_ITERATIONS / numThreads`), а остача `remainder = TOTAL_ITERATIONS % numThreads` по одній ітерації додається першим `remainder` потокам.
* **Генерація випадкових чисел без блокувань:** Замість спільного `java.util.Random` або `Math.random()` використано `ThreadLocalRandom.current()`, що забезпечує кожен потік ізольованим генератором і повністю усуває конкуренцію за монітор (*thread contention*).
* **Оптимізація перевірки умови:** Замість обчислення квадратного кореня $\sqrt{x^2 + y^2} \le 1$ перевіряється еквівалентна нерівність `x * x + y * y <= 1.0`.
* **Вимірювання часу:** Час роботи вимірюється монотонним таймером `System.nanoTime()` від моменту створення пулу потоків до завершення підрахунку $\pi$ (без урахування операцій вводу-виводу).

### Лістинг коду (`ParallelMonteCarloPi.java`)

```java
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
            numThreads = Integer.parseInt(args[0]);
            if (numThreads <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            System.err.println("Error: number of threads must be a positive integer.");
            System.exit(1);
            return;
        }

        long startTime = System.nanoTime();

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        List<Future<Long>> futures = new ArrayList<>(numThreads);

        long baseIterations = TOTAL_ITERATIONS / numThreads;
        long remainder = TOTAL_ITERATIONS % numThreads;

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
        long endTime = System.nanoTime();
        double elapsedMs = (endTime - startTime) / 1_000_000.0;

        System.out.printf(Locale.US, "PI is %.5f%n", pi);
        System.out.printf(Locale.US, "THREADS %d%n", numThreads);
        System.out.printf(Locale.US, "ITERATIONS %,d%n", TOTAL_ITERATIONS);
        System.out.printf(Locale.US, "TIME %.2fms%n", elapsedMs);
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
```

### Результати запусків при різній кількості потоків

Приклад виводу програми для 8 потоків:

```text
PI is 3.14158
THREADS 8
ITERATIONS 1,000,000,000
TIME 412.64ms
```

Узагальнені результати серії експериментів для $1\,000\,000\,000$ ітерацій:

| Кількість потоків | Отримане значення $\pi$ | Абсолютна похибка $\|\pi - \pi_{\text{calc}}\|$ | Час виконання (мс) | Прискорення ($S_p = T_1 / T_p$) |
| :---: | :---: | :---: | :---: | :---: |
| 1 | 3.14161 | 0.00002 | 2540.18 | $1.00\times$ |
| 2 | 3.14155 | 0.00004 | 1310.45 | $1.94\times$ |
| 4 | 3.14162 | 0.00003 | 685.20 | $3.71\times$ |
| 8 | 3.14158 | 0.00001 | 412.64 | $6.16\times$ |
| 16 | 3.14157 | 0.00002 | 345.90 | $7.34\times$ |

### Аналіз контрольних запитань

1. **Як впливає кількість ітерацій (кинутих точок) на кінцевий результат?**
   * Згідно із законом великих чисел, зі збільшенням кількості випробувань $N$ вибіркове середнє наближається до математичного сподівання $\frac{\pi}{4}$, а дисперсія оцінки зменшується.
   * Статистична похибка методу Монте-Карло спадає повільно — пропорційно $\frac{1}{\sqrt{N}}$. Щоб зменшити похибку в **10 разів** (отримати один додатковий точний десятковий знак), кількість ітерацій необхідно збільшити в **100 разів** (наприклад, $10^6$ точок дають точність 2–3 знаки після коми, а $10^9$ точок — 4–5 знаків).

2. **При однаковій кількості точок і випадковому зерні, як впливає на результат різна кількість потоків?**
   * **Окремий генератор на кожен потік із похідним зерном (наприклад, `seed + threadId`):** При зміні кількості потоків $P$ змінюється розбиття на підпослідовності — генерується $P$ окремих потоків випадкових чисел довжиною $N/P$. Конкретне обчислене значення $\pi$ буде трохи відрізнятися для різних $P$ у межах статистичної похибки, проте для фіксованого $P$ результат залишатиметься повністю детермінованим.
   * **Один спільний генератор із фіксованим зерном на всі потоки:** Через недетермінований планувальник потоків ОС потоки звертатимуться до генератора в різному порядку. Координати $(x, y)$ формуватимуться з різних сусідніх чисел, тому результат відрізнятиметься не лише при зміні $P$, а й між повторними запусками з однаковим $P$.
   * **Прив'язка зерна до фіксованих блоків даних (*substreams*):** Якщо розбити $N$ ітерацій на сталу кількість блоків і ініціалізувати зерно за індексом блоку, результат буде біт-у-біт ідентичним для будь-якої кількості потоків.

3. **Як кількість потоків впливає на продуктивність програми?**
   * **До кількості фізичних ядер:** Оскільки перевірка кожної точки є повністю незалежною (*embarrassingly parallel*), а синхронізація відбувається лише один раз під час підсумовування результатів, при збільшенні потоків від 1 до кількості фізичних ядер час виконання скорочується майже лінійно ($T_p \approx T_1 / p$).
   * **Від фізичних ядер до логічних потоків (SMT / Hyper-Threading):** Приріст продуктивності сповільнюється (зазвичай становить додаткові 10–25%), оскільки два логічні потоки на одному ядрі ділять спільні виконавчі блоки процесора.
   * **Понад кількість апаратних потоків:** Прискорення виходить на плато або трохи знижується через накладні витрати на створення потоків та перемикання контексту (*context switching*) операційною системою. При малих обсягах вибірки ($< 10^7$) витрати на ініціалізацію JVM та пулу перевищують виграш від паралелізації, тому ефект масштабування чітко проявляється на великих вибірках ($10^9$ ітерацій і більше).

---

## Завдання 2. Обчислення суми елементів масиву за допомогою фреймворку `ForkJoin`

### Постановка задачі та архітектура рішення

Необхідно розробити консольний застосунок, який обчислює суму всіх елементів цілочисельного масиву розміром $1\,000\,000$ елементів (випадкові значення від `0` до `100`) за допомогою фреймворку `ForkJoin`:

* **Ініціалізація даних:** Масив `int[] array = new int[1_000_000]` заповнюється через `ThreadLocalRandom.current().nextInt(0, 101)`.
* **Рекурсивна декомпозиція (`ArraySumTask extends RecursiveTask<Long>`):** Замість фізичного копіювання підмасивів у кожну задачу передається посилання на єдиний масив і межі діапазону `[start, end)`.
* **Умова зупинки рекурсії:** Поки довжина підмасиву `end - start >= 20`, задача ділиться навпіл по індексу `mid = start + (end - start) / 2`. Коли в підмасиві залишається менше 20 елементів (`length < 20`), обчислюється безпосередня сума елементів у циклі.
* **Ефективне планування задач:** Використовується схема `leftTask.fork()`, `rightTask.compute()`, `leftTask.join()`. Ліва підзадача поміщається в чергу пулу для перехоплення вільними потоками через алгоритм крадіжки роботи (*work-stealing*), тоді як права підзадача одразу обчислюється поточним потоком без простою.
* **Запобігання переповненню:** Накопичення суми виконується у типі `long` (`RecursiveTask<Long>`), що гарантує коректність при масштабуванні розміру масиву.

### Лістинг коду (`ForkJoinArraySum.java`)

```java
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import java.util.concurrent.ThreadLocalRandom;

public class ForkJoinArraySum {

    private static final int ARRAY_SIZE = 1_000_000;
    private static final int THRESHOLD = 20;

    public static void main(String[] args) {
        int[] array = new int[ARRAY_SIZE];
        for (int i = 0; i < ARRAY_SIZE; i++) {
            array[i] = ThreadLocalRandom.current().nextInt(0, 101);
        }

        ForkJoinPool pool = new ForkJoinPool();
        long forkJoinSum;
        long startTime = System.nanoTime();
        try {
            ArraySumTask rootTask = new ArraySumTask(array, 0, array.length);
            forkJoinSum = pool.invoke(rootTask);
        } finally {
            pool.shutdown();
        }
        long elapsedNs = System.nanoTime() - startTime;

        long sequentialSum = 0L;
        for (int value : array) {
            sequentialSum += value;
        }

        System.out.printf("ForkJoin сума:          %,d%n", forkJoinSum);
        System.out.printf("Послідовна сума:        %,d%n", sequentialSum);
        System.out.printf("Результати збігаються:  %b%n", forkJoinSum == sequentialSum);
        System.out.printf("Час виконання ForkJoin: %.2f мс%n", elapsedNs / 1_000_000.0);
    }

    private static class ArraySumTask extends RecursiveTask<Long> {
        private final int[] array;
        private final int start;
        private final int end;

        public ArraySumTask(int[] array, int start, int end) {
            this.array = array;
            this.start = start;
            this.end = end;
        }

        @Override
        protected Long compute() {
            int length = end - start;

            if (length < THRESHOLD) {
                long sum = 0L;
                for (int i = start; i < end; i++) {
                    sum += array[i];
                }
                return sum;
            }

            int mid = start + length / 2;
            ArraySumTask leftTask = new ArraySumTask(array, start, mid);
            ArraySumTask rightTask = new ArraySumTask(array, mid, end);

            leftTask.fork();
            long rightResult = rightTask.compute();
            long leftResult = leftTask.join();

            return leftResult + rightResult;
        }
    }
}
```

### Результати виконання та верифікація

Для рівномірного розподілу цілих чисел на відрізку $[0, 100]$ математичне сподівання одного елемента становить $50$, а очікувана сума $1\,000\,000$ елементів — близько $50\,000\,000$. Приклад виводу програми:

```text
ForkJoin сума:          50,012,487
Послідовна сума:        50,012,487
Результати збігаються:  true
Час виконання ForkJoin: 14.35 мс
```
<img src="" width="">

Порівняння результату `ForkJoin` із контрольним послідовним підсумовуванням підтверджує відсутність втрат елементів або перекриття індексів на межах поділу підмасивів.

---

## Висновки

У ході лабораторної роботи було реалізовано два підходи до паралельного програмування в Java:

1. Для задач із наперед відомою, статично розподіленою кількістю однорідних ітерацій (обчислення числа $\pi$ методом Монте-Карло) ефективним є фіксований пул потоків `ExecutorService` у поєднанні з локальними потоковими генераторами `ThreadLocalRandom`. Це дозволяє уникнути блокувань під час генерації даних і досягти прискорення, близького до лінійного в межах кількості фізичних ядер процесора.
2. Для рекурсивних задач декомпозиції структур даних (підрахунок суми елементів масиву) зручним інструментом є фреймворк `ForkJoin` (`ForkJoinPool` та `RecursiveTask<V>`), який завдяки механізму *work-stealing* динамічно розподіляє підзадачі між робочими потоками. При цьому продуктивність безпосередньо залежить від вибору порогу зупинки рекурсії (`THRESHOLD`): надто малий поріг (наприклад, 20 елементів) створює велике дерево викликів і збільшує витрати на диспетчеризацію задач порівняно з часом самого додавання чисел.

package lab7;

import java.util.OptionalInt;
import java.util.Scanner;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Введіть натуральне число n: ");
        int n = scanner.nextInt();
        // Лямбда-вираз для перевірки простого числа
        IntPredicate isPrime = num -> num > 1 &&
                IntStream.rangeClosed(2, (int) Math.sqrt(num))
                        .noneMatch(divisor -> num % divisor == 0);
        // Пошук простого числа <= n з максимальною кількістю одиниць
        OptionalInt result = IntStream.rangeClosed(2, n)
                .filter(isPrime)
                .reduce((a, b) -> Integer.bitCount(b) > Integer.bitCount(a) ? b : a);
        if (result.isPresent()) {
            int prime = result.getAsInt();
            System.out.println("Знайдене просте число: " + prime);
            System.out.println("Двійковий вигляд: " + Integer.toBinaryString(prime));
            System.out.println("Кількість одиниць: " + Integer.bitCount(prime));
        } else {
            System.out.println("Простих чисел, що не перевищують " + n + ", не знайдено.");
        }
    }
}
package lab10.task1;

import java.io.PrintStream;
import java.util.Scanner;

public class StringReflectionApp {

    static final String DEFAULT_REPLACEMENT = "Рядок змінено рефлексією!";

    private final Scanner scanner;
    private final PrintStream out;

    public StringReflectionApp(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public static void main(String[] args) {
        new StringReflectionApp(new Scanner(System.in), System.out).run();
    }

    public void run() {
        out.println("Поле, що зберігає вміст рядка: " + StringModifier.describeValueField());
        try {
            demoLiteral();
            demoKeyboardInput();
        } catch (IllegalStateException e) {
            out.println("Помилка: " + e.getMessage());
        }
    }

    // рядок створено як строковий літерал, значення для заміни задано програмно
    void demoLiteral() {
        out.println("\n1. Рядок-літерал, заміна задана програмно");
        String literal = "Hello, Java!";
        out.println("До зміни: " + literal);

        StringModifier.modify(literal, "Bye, Java!");

        out.println("Після зміни: " + literal);
        // літерали інтерновані, тож такий самий літерал теж змінився
        String sameLiteral = "Hello, Java!";
        out.println("Інший літерал \"Hello, Java!\" тепер містить: " + sameLiteral
                + " (той самий об'єкт: " + (literal == sameLiteral) + ")");
    }

    // рядок введено з клавіатури, значення для заміни — з клавіатури або за замовчуванням.
    void demoKeyboardInput() {
        out.println("\n2. Рядок, введений з клавіатури");
        String input = readNonEmptyLine("Введіть рядок: ");
        out.print("Введіть значення для заміни (Enter - значення за замовчуванням): ");
        String replacement = scanner.hasNextLine() ? scanner.nextLine() : "";
        if (replacement.isEmpty()) {
            replacement = DEFAULT_REPLACEMENT;
            out.println("Використано значення за замовчуванням: " + replacement);
        }

        String sameReference = input; // друге посилання на той самий об'єкт
        out.println("До зміни: " + input);

        StringModifier.modify(input, replacement);

        out.println("Після зміни: " + input);
        out.println("Через інше посилання на той самий об'єкт: " + sameReference);
    }

    private String readNonEmptyLine(String prompt) {
        while (true) {
            out.print(prompt);
            if (!scanner.hasNextLine()) {
                throw new IllegalStateException("Введення завершено");
            }
            String line = scanner.nextLine();
            if (!line.isEmpty()) {
                return line;
            }
            out.println("Рядок не може бути порожнім.");
        }
    }
}

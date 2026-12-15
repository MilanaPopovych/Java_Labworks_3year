import lab10.task1.StringModifier;
import lab10.task1.StringReflectionApp;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class StringModifierTest {

    @Test
    void modifiesStringLiteral() {
        String literal = "literal-test-1";
        StringModifier.modify(literal, "changed");
        assertEquals("changed", literal);
        assertEquals(7, literal.length());
    }

    @Test
    void literalChangeIsVisibleThroughStringPool() {
        String first = "pool-test-literal";
        StringModifier.modify(first, "pool-modified");
        String second = "pool-test-literal"; // той самий інтернований об'єкт
        assertSame(first, second);
        assertEquals("pool-modified", second);
    }

    @Test
    void modifiesStringCreatedAtRuntime() {
        // імітація рядка, введеного з клавіатури
        String input = new Scanner("keyboard input\n").nextLine();
        String alias = input;
        StringModifier.modify(input, "replaced");
        assertEquals("replaced", input);
        assertEquals("replaced", alias);
        assertSame(input, alias);
    }

    @Test
    void supportsLatinToCyrillicAndBack() {
        String latin = new String("abc");
        StringModifier.modify(latin, "Привіт");
        assertEquals("Привіт", latin);
        assertEquals('П', latin.charAt(0));

        String cyrillic = new String("Світ");
        StringModifier.modify(cyrillic, "World");
        assertEquals("World", cyrillic);
        assertEquals("WORLD", cyrillic.toUpperCase());
    }

    @Test
    void hashCodeIsRecalculatedAfterModification() {
        String s = new String("hash-before");
        int oldHash = s.hashCode(); // хеш кешується всередині String
        StringModifier.modify(s, "hash-after");
        assertNotEquals(oldHash, s.hashCode());
        assertEquals("hash-after".hashCode(), s.hashCode());
        assertEquals("hash-after", s);
    }

    @Test
    void replacementIsNotSharedWithTarget() {
        String target = new String("target");
        String replacement = new String("source");
        StringModifier.modify(target, replacement);
        StringModifier.modify(replacement, "other");
        assertEquals("source", target);
        assertEquals("other", replacement);
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> StringModifier.modify(null, "x"));
        assertThrows(NullPointerException.class, () -> StringModifier.modify(new String("x"), null));
    }

    @Test
    void describesValueField() {
        String description = StringModifier.describeValueField();
        assertTrue(description.contains("value"));
        assertTrue(description.contains("private"));
    }

    @Test
    void appShowsStringBeforeAndAfterChange() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new StringReflectionApp(new Scanner("\nтекст з клавіатури\nнове значення\n"), out).run();
        String output = buffer.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("До зміни: Hello, Java!"), output);
        assertTrue(output.contains("Після зміни: Bye, Java!"), output);
        assertTrue(output.contains("Рядок не може бути порожнім."), output);
        assertTrue(output.contains("До зміни: текст з клавіатури"), output);
        assertTrue(output.contains("Після зміни: нове значення"), output);
        assertTrue(output.contains("Через інше посилання на той самий об'єкт: нове значення"), output);
    }
}

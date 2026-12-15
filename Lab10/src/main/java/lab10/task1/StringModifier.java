package lab10.task1;

import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Modifier;
import java.util.Objects;

// змінює вміст String через закрите поле value (char[] до Java 8, byte[] з Java 9)
public final class StringModifier {

    public static final String REQUIRED_JVM_OPTION = "--add-opens java.base/java.lang=ALL-UNNAMED";

    private StringModifier() {
    }

    // замінює вміст target на вміст replacement (об'єкт target лишається тим самим)
    public static void modify(String target, String replacement) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(replacement, "replacement");
        if (target == replacement) {
            return;
        }
        try {
            Field valueField = accessibleField("value");
            Object replacementValue = valueField.get(replacement);
            valueField.set(target, copyArray(replacementValue));

            Field coderField = accessibleFieldOrNull("coder"); // з'явилось у Java 9
            if (coderField != null) {
                coderField.setByte(target, coderField.getByte(replacement));
            }
            Field hashField = accessibleFieldOrNull("hash");
            if (hashField != null) {
                hashField.setInt(target, 0); // хеш буде обчислено заново
            }
            Field hashIsZeroField = accessibleFieldOrNull("hashIsZero"); // з'явилось у Java 13
            if (hashIsZeroField != null) {
                hashIsZeroField.setBoolean(target, false);
            }
        } catch (InaccessibleObjectException e) {
            throw new IllegalStateException(
                    "Немає доступу до полів String. Запустіть JVM з опцією: " + REQUIRED_JVM_OPTION, e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Не вдалося змінити рядок через рефлексію", e);
        }
    }

    // повертає опис поля value у поточній JVM, наприклад "private final byte[] value"
    public static String describeValueField() {
        try {
            Field field = String.class.getDeclaredField("value");
            return Modifier.toString(field.getModifiers()) + " " + field.getType().getSimpleName() + " " + field.getName();
        } catch (NoSuchFieldException e) {
            return "поле value не знайдено";
        }
    }

    private static Field accessibleField(String name) throws NoSuchFieldException {
        Field field = String.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Field accessibleFieldOrNull(String name) {
        try {
            return accessibleField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private static Object copyArray(Object array) {
        if (array instanceof char[] chars) {   // Java 8 і раніше
            return chars.clone();
        }
        if (array instanceof byte[] bytes) {   // Java 9+
            return bytes.clone();
        }
        throw new IllegalStateException("Невідомий тип поля value: " + array.getClass());
    }
}

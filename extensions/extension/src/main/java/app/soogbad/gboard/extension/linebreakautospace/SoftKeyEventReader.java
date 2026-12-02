package app.soogbad.gboard.extension.linebreakautospace;

import android.view.KeyEvent;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads the typed text of one Gboard soft-key event. Members are found by shape rather than by
 * their obfuscated names, so a renamed field still resolves; any ambiguity throws.
 *
 * <p>Adapted from GboardShiftDeleteEventBinding in jasonwu1994/Gboard-patches (GPLv3).
 */
final class SoftKeyEventReader {
    private static final List<String> ACTION_NAMES = List.of("DOWN", "UP", "PRESS");
    private static final Set<String> NON_INPUT_ACTIONS = Set.of("DOWN", "UP", "ON_FOCUS");
    private static final String SOFT_KEY_DEF = "com.google.android.libraries.inputmethod.metadata.SoftKeyDef";

    private final Class<?> eventType;
    private final Field action;
    private final Field entries;
    private final Field hardwareEvent;
    private final Field keyDef;
    private final Field payload;

    private SoftKeyEventReader(Class<?> event) throws ReflectiveOperationException {
        eventType = event;
        action = uniqueField(event, "action enum", f -> hasActionNames(f.getType()));
        entries = uniqueField(event, "entry array", f -> f.getType().isArray()
                && hasEntryConstructor(f.getType().getComponentType()));
        hardwareEvent = uniqueField(event, "KeyEvent", f -> f.getType() == KeyEvent.class);
        keyDef = uniqueField(event, "SoftKeyDef", f -> f.getType().getName().equals(SOFT_KEY_DEF));
        payload = uniqueField(entries.getType().getComponentType(), "payload",
                f -> f.getType() == Object.class);
    }

    static SoftKeyEventReader resolve(Class<?> eventType) throws ReflectiveOperationException {
        return new SoftKeyEventReader(eventType);
    }

    Class<?> eventType() {
        return eventType;
    }

    /**
     * The text a soft key enters, "" for a soft key that enters no text, or null for events that
     * are not a soft-key input (hardware keys, touch down/up, focus, Gboard's internal notifications).
     */
    String typedText(Object event) throws ReflectiveOperationException {
        if (event == null || event.getClass() != eventType || hardwareEvent.get(event) != null
                || keyDef.get(event) == null) {
            return null;
        }
        Object kind = action.get(event);
        if (!(kind instanceof Enum<?> name) || NON_INPUT_ACTIONS.contains(name.name())) return null;
        Object data = entries.get(event);
        if (data == null || Array.getLength(data) != 1) return null;
        Object entry = Array.get(data, 0);
        if (entry == null) return null;
        return payload.get(entry) instanceof String text ? text : "";
    }

    private static boolean hasActionNames(Class<?> type) {
        if (!type.isEnum()) return false;
        Set<String> names = new HashSet<>();
        for (Object constant : type.getEnumConstants()) names.add(((Enum<?>) constant).name());
        return names.containsAll(ACTION_NAMES);
    }

    /** The entry is built with {@code (int code, Enum intention, Object payload, int flags)}. */
    private static boolean hasEntryConstructor(Class<?> type) {
        int found = 0;
        for (Constructor<?> candidate : type.getDeclaredConstructors()) {
            Class<?>[] p = candidate.getParameterTypes();
            if (p.length == 4 && p[0] == int.class && p[1].isEnum()
                    && p[2] == Object.class && p[3] == int.class) {
                found++;
            }
        }
        return found == 1;
    }

    private interface Shape {
        boolean matches(Field field);
    }

    private static Field uniqueField(Class<?> owner, String role, Shape shape)
            throws NoSuchFieldException {
        Field found = null;
        for (Field field : owner.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || !shape.matches(field)) continue;
            if (found != null) {
                throw new NoSuchFieldException("Soft-key " + role + " is ambiguous in " + owner.getName());
            }
            found = field;
        }
        if (found == null) {
            throw new NoSuchFieldException("Soft-key " + role + " missing in " + owner.getName());
        }
        found.setAccessible(true);
        return found;
    }
}

package app.soogbad.gboard.extension.linebreakautospace;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import android.view.KeyEvent;
import com.google.android.libraries.inputmethod.metadata.SoftKeyDef;
import org.junit.Test;

public class SoftKeyEventReaderTest {
    enum Action { PRESS, LONG_PRESS, DOWN, UP, ON_FOCUS }
    enum Intention { DEFAULT }

    // Mirrors Gboard's soft-key event: an action enum, one-entry array, key definition, hardware event and unrelated fields.
    static final class Entry {
        final int code;
        final Intention intention;
        final Object payload;
        final int flags;

        Entry(int code, Intention intention, Object payload, int flags) {
            this.code = code;
            this.intention = intention;
            this.payload = payload;
            this.flags = flags;
        }
    }

    static final class Event {
        Action action;
        Entry[] entries;
        SoftKeyDef key;
        KeyEvent hardware;
        long time;
        Object extra;
    }

    static final class AmbiguousEvent {
        Action first;
        Action second;
        Entry[] entries;
        KeyEvent hardware;
    }

    @Test public void readsTypedTextOfSoftKeyInputs() throws Exception {
        SoftKeyEventReader reader = SoftKeyEventReader.resolve(Event.class);
        assertEquals(".", reader.typedText(event(Action.PRESS, ".")));
        assertEquals("?", reader.typedText(event(Action.LONG_PRESS, "?")));
        assertEquals("", reader.typedText(event(Action.PRESS, null)));
    }

    @Test public void ignoresTouchPhasesFocusInternalAndMalformedEvents() throws Exception {
        SoftKeyEventReader reader = SoftKeyEventReader.resolve(Event.class);
        assertNull(reader.typedText(event(Action.DOWN, ".")));
        assertNull(reader.typedText(event(Action.UP, ".")));
        assertNull(reader.typedText(event(Action.ON_FOCUS, ".")));
        Event empty = event(Action.PRESS, ".");
        empty.entries = new Entry[0];
        assertNull(reader.typedText(empty));
        Event internal = event(Action.PRESS, "INSERT_CHARACTER");
        internal.key = null;
        assertNull(reader.typedText(internal));
        assertNull(reader.typedText(new Object()));
        assertNull(reader.typedText(null));
    }

    @Test public void ambiguousShapesFailInsteadOfGuessing() {
        assertThrows(NoSuchFieldException.class, () -> SoftKeyEventReader.resolve(AmbiguousEvent.class));
        assertThrows(NoSuchFieldException.class, () -> SoftKeyEventReader.resolve(Entry.class));
    }

    private static Event event(Action action, Object payload) {
        Event event = new Event();
        event.action = action;
        event.key = new SoftKeyDef();
        event.entries = new Entry[] {new Entry(46, Intention.DEFAULT, payload, 0)};
        return event;
    }
}

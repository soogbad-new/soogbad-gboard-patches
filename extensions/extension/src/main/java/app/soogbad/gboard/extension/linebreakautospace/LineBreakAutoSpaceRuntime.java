package app.soogbad.gboard.extension.linebreakautospace;

import android.inputmethodservice.InputMethodService;
import android.os.SystemClock;
import android.view.inputmethod.InputConnection;

/**
 * Entry points for restoring auto-space after punctuation at the end of a line. Gboard's native
 * decoder only auto-spaces when nothing follows the cursor, so a typed punctuation key arms a
 * check that runs once the editor reports the committed text; the decoder context is untouched.
 *
 * <p>Input and selection entries run on the keyboard's UI thread and never throw; any failure
 * switches the feature off for the rest of the process.
 */
@SuppressWarnings("unused")
public final class LineBreakAutoSpaceRuntime {
    private static final long ARM_TIMEOUT_MS = 1_000L;

    private static volatile boolean autoSpaceAllowed;
    private static volatile SoftKeyEventReader reader;
    private static volatile Throwable failure;

    private static char armed;
    private static long armedAtMs;
    private static int ownSpaceEnd = -1;

    private LineBreakAutoSpaceRuntime() {}

    /** Decoder runtime-params entry; may run off the UI thread. */
    public static void onRuntimeParams(byte[] request) {
        try {
            Boolean allowed = LineBreakAutoSpacePolicy.autoSpaceAfterPunctuation(request);
            if (allowed != null) autoSpaceAllowed = allowed;
        } catch (Throwable ignored) {
            // Keeps the last known decision.
        }
    }

    /** Input event entry: arms on a typed . , ? or ! and disarms on any other soft key. */
    public static void onInputEvent(Object service, Object event) {
        if (event == null || failure != null) return;
        try {
            String text = readerFor(event.getClass()).typedText(event);
            if (text == null) return;
            if (text.length() == 1 && LineBreakAutoSpacePolicy.isAutoSpacePunctuation(text.charAt(0))) {
                armed = text.charAt(0);
                armedAtMs = SystemClock.uptimeMillis();
            } else {
                armed = 0;
                ownSpaceEnd = -1;
            }
        } catch (Throwable error) {
            disable(error);
        }
    }

    /** Selection entry: applies the end-of-text auto-space once the armed punctuation is committed. */
    public static void onUpdateSelection(Object service, int oldSelStart, int oldSelEnd,
            int newSelStart, int newSelEnd, int candidatesStart, int candidatesEnd) {
        char typed = armed;
        if (typed == 0 || failure != null) return;
        try {
            if (SystemClock.uptimeMillis() - armedAtMs > ARM_TIMEOUT_MS || !autoSpaceAllowed) {
                armed = 0;
                return;
            }
            if (newSelStart != newSelEnd || newSelStart < 1 || candidatesStart != -1) return;
            if (!(service instanceof InputMethodService ime)) return;
            InputConnection connection = ime.getCurrentInputConnection();
            if (connection == null) return;
            CharSequence before = connection.getTextBeforeCursor(3, 0);
            if (before == null || before.length() == 0
                    || before.charAt(before.length() - 1) != typed) {
                return;
            }
            armed = 0;
            boolean ownSpaceBefore = ownSpaceEnd >= 0 && newSelStart == ownSpaceEnd + 1;
            ownSpaceEnd = -1;
            CharSequence after = connection.getTextAfterCursor(1, 0);
            switch (LineBreakAutoSpacePolicy.decide(before, after, ownSpaceBefore)) {
                case INSERT_SPACE -> {
                    connection.commitText(" ", 1);
                    ownSpaceEnd = newSelStart + 1;
                }
                case MOVE_SPACE -> {
                    connection.beginBatchEdit();
                    try {
                        connection.deleteSurroundingText(2, 0);
                        connection.commitText(typed + " ", 1);
                    } finally {
                        connection.endBatchEdit();
                    }
                    ownSpaceEnd = newSelStart;
                }
                case NONE -> { }
            }
        } catch (Throwable error) {
            disable(error);
        }
    }

    /** The error that switched the feature off for this process, or null while it is usable. */
    public static Throwable failure() {
        return failure;
    }

    private static SoftKeyEventReader readerFor(Class<?> eventType)
            throws ReflectiveOperationException {
        SoftKeyEventReader current = reader;
        if (current != null && current.eventType() == eventType) return current;
        current = SoftKeyEventReader.resolve(eventType);
        reader = current;
        return current;
    }

    private static void disable(Throwable error) {
        failure = error;
        armed = 0;
        ownSpaceEnd = -1;
    }
}

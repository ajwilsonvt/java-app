package toolsuite.workbench;

import java.util.ArrayDeque;
import java.util.Deque;

/** Undo and redo over immutable values. Only the values are kept, never their effects. */
public final class History<T> {

    private static final int MAX_DEPTH = 200;

    private final Deque<T> past = new ArrayDeque<>();
    private final Deque<T> future = new ArrayDeque<>();
    private T present;

    public History(T initial) {
        present = initial;
    }

    public T present() {
        return present;
    }

    public void push(T next) {
        if (next.equals(present)) {
            return;
        }
        past.push(present);
        if (past.size() > MAX_DEPTH) {
            past.removeLast();
        }
        present = next;
        future.clear();
    }

    public boolean canUndo() {
        return !past.isEmpty();
    }

    public boolean canRedo() {
        return !future.isEmpty();
    }

    public void undo() {
        if (canUndo()) {
            future.push(present);
            present = past.pop();
        }
    }

    public void redo() {
        if (canRedo()) {
            past.push(present);
            present = future.pop();
        }
    }
}

package fshesa;

import java.util.ArrayDeque;
import java.util.function.Supplier;

/**
 * Object Pooling: në vend që të krijojmë objekte të reja me "new" çdo frame
 * (gjë që e lodh Garbage Collector-in dhe ul FPS-në), i ripërdorim ato.
 *
 *     Particle p = pool.obtain();   // pa new
 *     ...
 *     pool.free(p);                 // kthehet në pishinë
 */
public class Pool<T> {

    private final ArrayDeque<T> free = new ArrayDeque<>();
    private final Supplier<T> factory;

    public Pool(Supplier<T> factory, int prefill) {
        this.factory = factory;
        for (int i = 0; i < prefill; i++) {
            free.push(factory.get());
        }
    }

    public T obtain() {
        T t = free.poll();
        return t != null ? t : factory.get();
    }

    public void free(T t) {
        free.push(t);
    }

    public int available() {
        return free.size();
    }
}

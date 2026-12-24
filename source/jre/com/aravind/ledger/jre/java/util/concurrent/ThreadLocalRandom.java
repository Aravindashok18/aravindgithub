package java.util.concurrent;

/** Browser version: one JavaScript thread, so one shared instance. */
public final class ThreadLocalRandom {
    private static final ThreadLocalRandom INSTANCE = new ThreadLocalRandom();

    private ThreadLocalRandom() { }

    public static ThreadLocalRandom current() { return INSTANCE; }

    public int nextInt(int origin, int bound) {
        return origin + (int) Math.floor(Math.random() * (bound - origin));
    }
}

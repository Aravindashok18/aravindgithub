package java.lang;

/** Browser version: a page can't block, so sleep() returns at once and only adds up the waiting time. */
public class Thread {
    private static final Thread MAIN = new Thread();
    public static long sleptMillis;

    public static Thread currentThread() { return MAIN; }

    public static void sleep(long millis) throws InterruptedException {
        if (millis < 0) {
            throw new InterruptedException();
        }
        sleptMillis += millis;
    }

    public void interrupt() { }
}

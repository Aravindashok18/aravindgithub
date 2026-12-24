package java.time;

/** Browser version of java.time.Instant: just the parts the ledger uses. */
public final class Instant implements Comparable<Instant> {
    private final double epochMilli;

    private Instant(double epochMilli) { this.epochMilli = epochMilli; }

    public static Instant now() { return new Instant(currentTime()); }
    public static Instant ofEpochMilli(long millis) { return new Instant((double) millis); }

    public double millis() { return epochMilli; }

    @Override
    public int compareTo(Instant o) { return Double.compare(epochMilli, o.epochMilli); }

    @Override
    public boolean equals(Object o) { return o instanceof Instant && ((Instant) o).epochMilli == epochMilli; }

    @Override
    public int hashCode() { return (int) (epochMilli % 1000003); }

    @Override
    public String toString() { return iso(epochMilli); }

    private static native double currentTime() /*-{ return Date.now(); }-*/;
    private static native String iso(double ms) /*-{ return new Date(ms).toISOString(); }-*/;
}

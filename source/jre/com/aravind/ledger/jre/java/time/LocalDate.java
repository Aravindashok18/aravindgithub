package java.time;

/** Browser version of java.time.LocalDate: the ledger only stores it. */
public final class LocalDate {
    private final String iso;

    private LocalDate(String iso) { this.iso = iso; }

    public static LocalDate now() { return new LocalDate(Instant.now().toString().substring(0, 10)); }

    @Override
    public String toString() { return iso; }
}

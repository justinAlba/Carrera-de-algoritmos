import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Utilidades para mostrar tiempos, horas y memoria. */
public final class Formato {
    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-MX"));
    private static final DecimalFormat D3 = new DecimalFormat("#,##0.000", SIMBOLOS);
    private static final DecimalFormat D2 = new DecimalFormat("#,##0.00", SIMBOLOS);
    private static final DecimalFormat D0 = new DecimalFormat("#,##0", SIMBOLOS);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSSSSS");

    private Formato() { }

    /** Tiempo con la unidad más legible (ns, µs, ms o s). */
    public static synchronized String tiempo(long ns) {
        if (ns < 0) return "—";
        if (ns < 1_000) return ns + " ns";
        if (ns < 1_000_000) return D3.format(ns / 1e3) + " µs";
        if (ns < 1_000_000_000L) return D3.format(ns / 1e6) + " ms";
        return D3.format(ns / 1e9) + " s";
    }

    public static synchronized String ms(long ns)    { return ns < 0 ? "—" : D3.format(ns / 1e6); }
    public static synchronized String ns(long ns)    { return ns < 0 ? "—" : D0.format(ns); }
    public static synchronized String entero(long v) { return D0.format(v); }

    public static String hora(LocalTime t) { return t == null ? "—" : t.format(HORA); }

    public static synchronized String bytes(long b) {
        if (b < 0) return "N/D";
        if (b < 1024) return b + " B";
        if (b < 1024L * 1024) return D2.format(b / 1024.0) + " KB";
        return D2.format(b / (1024.0 * 1024)) + " MB";
    }
}

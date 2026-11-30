import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** Genera el arreglo aleatorio que comparten todos los algoritmos. */
public final class GeneradorDatos {
    public static final int MIN = 1;
    public static final int MAX = 1_000_000;

    private GeneradorDatos() { }

    public static int[] generar(int n) {
        Random r = new Random();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = MIN + r.nextInt(MAX - MIN + 1);
        return a;
    }

    /** Elige un número que sí existe en el arreglo, en una posición al azar. */
    public static int elegirObjetivo(int[] a) {
        return a[ThreadLocalRandom.current().nextInt(a.length)];
    }
}

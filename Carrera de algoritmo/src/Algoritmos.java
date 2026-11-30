/**
 * Implementación de los algoritmos de ordenamiento y búsqueda.
 * Cada algoritmo cuenta las comparaciones que realiza, lo que permite
 * contrastar la teoría (O(n²), O(n log n), O(n), O(log n)) con la práctica.
 */
public final class Algoritmos {

    private Algoritmos() { }

    /** Resultado de una búsqueda: índice encontrado (-1 si no existe) y comparaciones. */
    public record ResultadoBusqueda(int indice, long comparaciones) { }

    // ------------------------------------------------------------------
    //  ORDENAMIENTO
    // ------------------------------------------------------------------

    /**
     * Bubble Sort: recorre el arreglo comparando pares vecinos e intercambiándolos
     * si están en desorden. En cada pasada el mayor "burbujea" hasta el final.
     * Tiempo: O(n²) peor/promedio, O(n) mejor (si ya está ordenado). Memoria extra: O(1).
     */
    public static long bubbleSort(int[] a, Progreso p) {
        int n = a.length;
        long comparaciones = 0;
        double total = (double) n * n;
        for (int i = 0; i < n - 1; i++) {
            boolean huboIntercambio = false;
            int limite = n - 1 - i;
            for (int j = 0; j < limite; j++) {
                comparaciones++;
                if (a[j] > a[j + 1]) {
                    int t = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = t;
                    huboIntercambio = true;
                }
            }
            if (!huboIntercambio) break;          // ya está ordenado
            p.verificarCancelacion();
            double restante = n - 1 - i;          // el trabajo pendiente decrece como (n-i)²
            p.set(1 - (restante * restante) / total);
        }
        p.set(1);
        return comparaciones;
    }

    /**
     * Insertion Sort: toma cada elemento y lo inserta en su lugar dentro de la
     * parte izquierda que ya está ordenada, desplazando los mayores una posición.
     * Tiempo: O(n²) peor/promedio, O(n) mejor. Memoria extra: O(1).
     */
    public static long insertionSort(int[] a, Progreso p) {
        int n = a.length;
        long comparaciones = 0;
        double total = (double) n * n;
        for (int i = 1; i < n; i++) {
            int clave = a[i];
            int j = i - 1;
            while (j >= 0) {
                comparaciones++;
                if (a[j] > clave) {
                    a[j + 1] = a[j];
                    j--;
                } else {
                    break;
                }
            }
            a[j + 1] = clave;
            if ((i & 255) == 0) {                 // el trabajo acumulado crece como i²
                p.verificarCancelacion();
                p.set((double) i * i / total);
            }
        }
        p.set(1);
        return comparaciones;
    }

    /**
     * Quick Sort (partición de Hoare, pivote central).
     * Divide el arreglo en dos partes (menores y mayores que el pivote) y
     * ordena cada parte recursivamente: "divide y vencerás".
     * Tiempo: O(n log n) promedio, O(n²) peor caso. Memoria extra: O(log n) de pila,
     * porque siempre se hace recursión sobre la mitad más pequeña.
     */
    public static final class QuickSort {
        private final Progreso progreso;
        private long comparaciones;
        private int profundidadMaxima;
        private int finalizados;
        private int n;

        public QuickSort(Progreso progreso) { this.progreso = progreso; }

        public long ordenar(int[] a) {
            n = a.length;
            if (n > 0) quickSort(a, 0, n - 1, 1);
            progreso.set(1);
            return comparaciones;
        }

        public int getProfundidadMaxima() { return profundidadMaxima; }

        private void quickSort(int[] a, int bajo, int alto, int profundidad) {
            if (profundidad > profundidadMaxima) profundidadMaxima = profundidad;
            while (bajo < alto) {
                int pivote = a[bajo + ((alto - bajo) >>> 1)];
                int i = bajo - 1;
                int j = alto + 1;
                while (true) {
                    do { i++; comparaciones++; } while (a[i] < pivote);
                    do { j--; comparaciones++; } while (a[j] > pivote);
                    if (i >= j) break;
                    int t = a[i];
                    a[i] = a[j];
                    a[j] = t;
                }
                // Recursión sobre la parte pequeña, iteración sobre la grande -> pila O(log n)
                if (j - bajo < alto - j) {
                    quickSort(a, bajo, j, profundidad + 1);
                    bajo = j + 1;
                } else {
                    quickSort(a, j + 1, alto, profundidad + 1);
                    alto = j;
                }
            }
            // Cada llamada termina dejando exactamente un elemento en su lugar final
            if (++finalizados % 1024 == 0) progreso.set((double) finalizados / n);
        }
    }

    // ------------------------------------------------------------------
    //  BÚSQUEDA
    // ------------------------------------------------------------------

    /**
     * Búsqueda secuencial (lineal): revisa los elementos uno por uno.
     * Funciona con arreglos desordenados. Tiempo: O(n).
     */
    public static ResultadoBusqueda busquedaSecuencial(int[] a, int objetivo) {
        long comparaciones = 0;
        for (int i = 0; i < a.length; i++) {
            comparaciones++;
            if (a[i] == objetivo) return new ResultadoBusqueda(i, comparaciones);
        }
        return new ResultadoBusqueda(-1, comparaciones);
    }

    /**
     * Búsqueda binaria: compara con el elemento central y descarta la mitad
     * donde no puede estar el objetivo. REQUIERE un arreglo ordenado. Tiempo: O(log n).
     */
    public static ResultadoBusqueda busquedaBinaria(int[] ordenado, int objetivo) {
        long comparaciones = 0;
        int bajo = 0;
        int alto = ordenado.length - 1;
        while (bajo <= alto) {
            int medio = bajo + ((alto - bajo) >>> 1);
            comparaciones++;
            if (ordenado[medio] == objetivo) return new ResultadoBusqueda(medio, comparaciones);
            if (ordenado[medio] < objetivo) bajo = medio + 1;
            else alto = medio - 1;
        }
        return new ResultadoBusqueda(-1, comparaciones);
    }
}

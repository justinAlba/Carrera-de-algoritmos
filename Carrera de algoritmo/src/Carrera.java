import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;

/**
 * Motor de la carrera. Cada algoritmo corre en su propio hilo (Thread).
 *
 * Funcionamiento:
 *  1. Cada hilo hace su propia COPIA del arreglo original (fuera del cronómetro).
 *  2. Todos esperan en la "línea de salida" (CountDownLatch salida).
 *  3. El hilo principal da el disparo de salida -> todos arrancan al mismo tiempo.
 *  4. La búsqueda binaria espera (CompletableFuture) a que Quick Sort entregue
 *     el arreglo ordenado, porque solo puede buscar en un arreglo ordenado.
 *  5. Un hilo monitor muestrea la memoria del proceso durante toda la carrera.
 */
public class Carrera {

    public static final int BUBBLE = 0, INSERTION = 1, QUICK = 2, SECUENCIAL = 3, BINARIA = 4;
    public static final int TOTAL = 5;

    public static final String ORDENAMIENTO = "Ordenamiento";
    public static final String BUSQUEDA = "Búsqueda";

    public static final String[] NOMBRES = {
            "Bubble Sort", "Insertion Sort", "Quick Sort", "Búsqueda Secuencial", "Búsqueda Binaria"};
    public static final String[] TIPOS = {ORDENAMIENTO, ORDENAMIENTO, ORDENAMIENTO, BUSQUEDA, BUSQUEDA};
    public static final String[] COMPLEJIDAD = {"O(n²)", "O(n²)", "O(n log n)", "O(n)", "O(log n)"};
    public static final String[] MEMORIA_AUX = {"O(1)", "O(1)", "O(log n) pila", "O(1)", "O(1)"};

    private static final ThreadMXBean MX = ManagementFactory.getThreadMXBean();

    private final Progreso[] progresos = new Progreso[TOTAL];
    private volatile long memoriaActual;
    private volatile boolean cancelada;
    private volatile boolean monitorActivo;
    private long memPico, memSuma, memMuestras;

    public Carrera() {
        for (int i = 0; i < TOTAL; i++) progresos[i] = new Progreso();
    }

    private static boolean calentado;

    /**
     * Calentamiento de la JVM: la primera ejecución incluye carga de clases y compilación JIT,
     * lo que distorsiona tiempos y memoria. Se corre una carrera pequeña y se descarta.
     */
    public static synchronized void calentar() throws InterruptedException {
        if (calentado) return;
        for (int i = 0; i < 3; i++) {
            int[] d = GeneradorDatos.generar(3_000);
            new Carrera().ejecutar(d, GeneradorDatos.elegirObjetivo(d));
        }
        calentado = true;
    }

    public Progreso getProgreso(int i) { return progresos[i]; }
    public long getMemoriaActual()      { return memoriaActual; }

    public void cancelar() {
        cancelada = true;
        for (Progreso p : progresos) p.cancelar();
    }

    /** Ejecuta la carrera completa y espera a que todos los hilos terminen. */
    public ResumenCarrera ejecutar(int[] original, int objetivo) throws InterruptedException {
        final int n = original.length;
        final int[] esperado = original.clone();     // referencia para verificar los resultados
        Arrays.sort(esperado);

        Resultado[] res = new Resultado[TOTAL];
        for (int i = 0; i < TOTAL; i++) res[i] = new Resultado(i, NOMBRES[i], TIPOS[i], COMPLEJIDAD[i], MEMORIA_AUX[i]);

        // ---- Memoria ANTES de iniciar ----
        Runtime rt = Runtime.getRuntime();
        System.gc();
        Thread.sleep(150);
        long memAntes = usada(rt);
        memoriaActual = memAntes;

        // ---- Monitor de memoria DURANTE la ejecución ----
        memPico = memAntes;
        memSuma = 0;
        memMuestras = 0;
        monitorActivo = true;
        Thread monitor = new Thread(() -> {
            while (monitorActivo) {
                long u = usada(rt);
                memoriaActual = u;
                if (u > memPico) memPico = u;
                memSuma += u;
                memMuestras++;
                try { Thread.sleep(2); } catch (InterruptedException e) { return; }
            }
        }, "Monitor-Memoria");
        monitor.setDaemon(true);
        monitor.start();

        // ---- Preparar hilos ----
        CountDownLatch listos = new CountDownLatch(TOTAL);
        CountDownLatch salida = new CountDownLatch(1);
        CompletableFuture<int[]> ordenadoPorQuick = new CompletableFuture<>();
        Trabajo[] trabajos = crearTrabajos(original, esperado, objetivo, ordenadoPorQuick);

        Thread[] hilos = new Thread[TOTAL];
        for (int i = 0; i < TOTAL; i++) {
            final int idx = i;
            hilos[i] = new Thread(() -> correr(idx, trabajos[idx], res[idx], listos, salida, ordenadoPorQuick),
                    "Hilo-" + NOMBRES[i]);
            hilos[i].start();
        }

        listos.await();                       // todos copiaron su arreglo y están en la línea de salida
        long inicioCarrera = System.nanoTime();
        salida.countDown();                   // ¡DISPARO DE SALIDA! todos arrancan a la vez
        for (Thread h : hilos) h.join();      // esperar a que todos crucen la meta
        long duracion = System.nanoTime() - inicioCarrera;

        monitorActivo = false;
        monitor.join();

        // ---- Memoria al FINALIZAR ----
        long memDespues = usada(rt);
        long promedio = memMuestras == 0 ? memAntes : memSuma / memMuestras;

        return new ResumenCarrera(n, objetivo, memAntes, Math.max(memPico, memDespues), promedio,
                memDespues, duracion, cancelada, List.of(res));
    }

    // ------------------------------------------------------------------

    /** Lo que hace cada hilo. Solo ejecutar() está dentro del cronómetro. */
    private interface Trabajo {
        default void preparar() { }
        default void esperarRequisitos() throws Exception { }
        void ejecutar(Resultado r);
        default void verificar(Resultado r) { }
    }

    private void correr(int i, Trabajo t, Resultado r, CountDownLatch listos, CountDownLatch salida,
                        CompletableFuture<int[]> ordenadoPorQuick) {
        Progreso p = progresos[i];
        long bytes0 = bytesAsignadosHilo();
        boolean preparado = false;
        try {
            t.preparar();                         // copia del arreglo (no se cronometra)
            preparado = true;
        } catch (Throwable e) {
            fallo(r, p, e);
        } finally {
            listos.countDown();
        }
        try {
            if (!preparado) return;
            salida.await();

            long espera0 = System.nanoTime();
            t.esperarRequisitos();
            r.esperaNs = System.nanoTime() - espera0;

            r.inicio = LocalTime.now();
            long t0 = System.nanoTime();
            p.iniciar(t0);
            t.ejecutar(r);                        // <<< parte cronometrada
            long t1 = System.nanoTime();
            r.fin = LocalTime.now();
            p.terminar(t1);

            r.nanos = t1 - t0;
            long bytes1 = bytesAsignadosHilo();
            r.bytesAsignados = (bytes0 < 0 || bytes1 < 0) ? -1 : bytes1 - bytes0;
            r.completado = true;
            t.verificar(r);
        } catch (CancellationException e) {
            p.setEstado(Progreso.Estado.CANCELADO);
            r.detalle = "Detenido por el usuario";
        } catch (Throwable e) {
            fallo(r, p, e);
        } finally {
            if (i == QUICK && !ordenadoPorQuick.isDone())
                ordenadoPorQuick.completeExceptionally(new IllegalStateException("Quick Sort no terminó"));
        }
    }

    private static void fallo(Resultado r, Progreso p, Throwable e) {
        Throwable causa = (e instanceof ExecutionException && e.getCause() != null) ? e.getCause() : e;
        if (causa instanceof CancellationException) {
            p.setEstado(Progreso.Estado.CANCELADO);
            r.detalle = "Detenido por el usuario";
        } else {
            p.setEstado(Progreso.Estado.ERROR);
            r.detalle = "Error: " + causa.getMessage();
        }
    }

    /** Base para los tres ordenamientos: cada uno trabaja sobre su propia copia. */
    private abstract static class OrdenarCopia implements Trabajo {
        final int[] original, esperado;
        int[] copia;

        OrdenarCopia(int[] original, int[] esperado) { this.original = original; this.esperado = esperado; }

        public void preparar() { copia = Arrays.copyOf(original, original.length); }

        public void verificar(Resultado r) {
            r.correcto = Arrays.equals(copia, esperado);
            r.detalle = (r.correcto ? "Arreglo ordenado correctamente" : "ERROR: el arreglo quedó mal ordenado") + r.detalle;
        }
    }

    private Trabajo[] crearTrabajos(int[] original, int[] esperado, int objetivo, CompletableFuture<int[]> ordenadoPorQuick) {
        Trabajo[] t = new Trabajo[TOTAL];

        t[BUBBLE] = new OrdenarCopia(original, esperado) {
            public void ejecutar(Resultado r) { r.comparaciones = Algoritmos.bubbleSort(copia, progresos[BUBBLE]); }
        };

        t[INSERTION] = new OrdenarCopia(original, esperado) {
            public void ejecutar(Resultado r) { r.comparaciones = Algoritmos.insertionSort(copia, progresos[INSERTION]); }
        };

        t[QUICK] = new OrdenarCopia(original, esperado) {
            public void ejecutar(Resultado r) {
                Algoritmos.QuickSort qs = new Algoritmos.QuickSort(progresos[QUICK]);
                r.comparaciones = qs.ordenar(copia);
                r.detalle = " (profundidad máx. de recursión: " + qs.getProfundidadMaxima() + ")";
                ordenadoPorQuick.complete(copia);     // entrega el arreglo ordenado a la búsqueda binaria
            }
        };

        t[SECUENCIAL] = new Trabajo() {
            Algoritmos.ResultadoBusqueda rb;
            public void ejecutar(Resultado r) {
                rb = Algoritmos.busquedaSecuencial(original, objetivo);   // sobre el arreglo DESORDENADO
                r.comparaciones = rb.comparaciones();
            }
            public void verificar(Resultado r) {
                boolean existe = Arrays.binarySearch(esperado, objetivo) >= 0;
                r.correcto = rb.indice() < 0 ? !existe : original[rb.indice()] == objetivo;
                r.detalle = rb.indice() >= 0
                        ? "Encontrado en el índice " + rb.indice() + " del arreglo original"
                        : "No encontrado";
            }
        };

        t[BINARIA] = new Trabajo() {
            int[] ordenado;
            Algoritmos.ResultadoBusqueda rb;
            public void esperarRequisitos() throws Exception {
                progresos[BINARIA].setEstado(Progreso.Estado.ESPERANDO_DATOS);
                ordenado = ordenadoPorQuick.get();     // espera a que Quick Sort termine
            }
            public void ejecutar(Resultado r) {
                rb = Algoritmos.busquedaBinaria(ordenado, objetivo);      // sobre el arreglo ORDENADO
                r.comparaciones = rb.comparaciones();
            }
            public void verificar(Resultado r) {
                boolean existe = Arrays.binarySearch(esperado, objetivo) >= 0;
                r.correcto = rb.indice() < 0 ? !existe : ordenado[rb.indice()] == objetivo;
                r.detalle = (rb.indice() >= 0
                        ? "Encontrado en el índice " + rb.indice() + " del arreglo ordenado"
                        : "No encontrado")
                        + " (esperó " + Formato.tiempo(r.esperaNs) + " a Quick Sort)";
            }
        };
        return t;
    }

    // ------------------------------------------------------------------

    private static long usada(Runtime rt) { return rt.totalMemory() - rt.freeMemory(); }

    /** Bytes reservados en el heap por el hilo actual (extensión de HotSpot / OpenJDK). */
    private static long bytesAsignadosHilo() {
        if (MX instanceof com.sun.management.ThreadMXBean s && s.isThreadAllocatedMemorySupported()) {
            if (!s.isThreadAllocatedMemoryEnabled()) s.setThreadAllocatedMemoryEnabled(true);
            return s.getCurrentThreadAllocatedBytes();
        }
        return -1;
    }
}

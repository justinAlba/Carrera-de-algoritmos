import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Punto de entrada.
 *   java Main                         -> interfaz gráfica
 *   java Main --consola 1000 5000 ... -> modo texto (una carrera por cada tamaño)
 */
public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equalsIgnoreCase("--consola")) {
            modoConsola(args);
            return;
        }
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(VentanaCarrera::new);
    }

    private static void modoConsola(String[] args) throws InterruptedException {
        int[] tamanos = args.length > 1 ? new int[args.length - 1] : new int[]{1_000, 5_000, 10_000, 50_000};
        for (int i = 1; i < args.length; i++) tamanos[i - 1] = Integer.parseInt(args[i]);

        System.out.println("CARRERA DE ALGORITMOS - procesadores disponibles: " + Runtime.getRuntime().availableProcessors());
        Carrera.calentar();
        for (int n : tamanos) {
            int[] datos = GeneradorDatos.generar(n);
            int objetivo = GeneradorDatos.elegirObjetivo(datos);
            ResumenCarrera r = new Carrera().ejecutar(datos, objetivo);

            System.out.println();
            System.out.println("=".repeat(150));
            System.out.printf("Tamaño del arreglo: %s   |   Número buscado: %s   |   Duración de la carrera: %s%n",
                    Formato.entero(n), Formato.entero(objetivo), Formato.tiempo(r.duracionNs));
            System.out.printf("Memoria  antes: %s   durante (pico): %s   durante (prom.): %s   al finalizar: %s%n",
                    Formato.bytes(r.memAntes), Formato.bytes(r.memPico), Formato.bytes(r.memPromedio), Formato.bytes(r.memDespues));
            System.out.println("-".repeat(150));
            System.out.printf("%-4s %-20s %-16s %-16s %14s %16s %12s %15s  %s%n",
                    "Pos", "Algoritmo", "Inicio", "Fin", "ms", "ns", "Memoria", "Comparaciones", "Resultado");
            for (Resultado x : r.ranking) {
                System.out.printf("%-4s %-20s %-16s %-16s %14s %16s %12s %15s  %s%s%n",
                        x.posicion + "°", x.algoritmo, Formato.hora(x.inicio), Formato.hora(x.fin), Formato.ms(x.nanos),
                        Formato.ns(x.nanos), Formato.bytes(x.bytesAsignados), Formato.entero(x.comparaciones),
                        x.correcto ? "[OK] " : "[FALLA] ", x.detalle);
            }
            Resultado g = r.ganador();
            System.out.println("GANADOR: " + g.algoritmo + " (" + Formato.tiempo(g.nanos) + ")"
                    + "   |   Ordenamiento más rápido: " + r.ganador(Carrera.ORDENAMIENTO).algoritmo
                    + "   |   Mayor memoria: " + r.mayorMemoria().algoritmo);
        }
    }
}

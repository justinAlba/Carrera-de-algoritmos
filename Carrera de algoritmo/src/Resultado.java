import java.time.LocalTime;

/** Mediciones de un algoritmo en una carrera. */
public class Resultado {
    public final int indice;
    public final String algoritmo;
    public final String tipo;
    public final String complejidadTiempo;
    public final String memoriaAuxiliar;

    public LocalTime inicio;
    public LocalTime fin;
    public long nanos = -1;            // tiempo total medido con System.nanoTime()
    public long esperaNs;              // tiempo que esperó por requisitos (búsqueda binaria)
    public long bytesAsignados = -1;   // memoria reservada en el heap por el hilo del algoritmo
    public long comparaciones;
    public boolean completado;
    public boolean correcto;
    public String detalle = "";
    public int posicion;               // lugar en el ranking (1 = ganador)

    public Resultado(int indice, String algoritmo, String tipo, String complejidadTiempo, String memoriaAuxiliar) {
        this.indice = indice;
        this.algoritmo = algoritmo;
        this.tipo = tipo;
        this.complejidadTiempo = complejidadTiempo;
        this.memoriaAuxiliar = memoriaAuxiliar;
    }

    public double milisegundos() { return nanos / 1_000_000.0; }
}

import java.util.concurrent.CancellationException;

/**
 * Estado y avance de un "corredor" (algoritmo) durante la carrera.
 * Lo escribe el hilo del algoritmo y lo lee la interfaz gráfica,
 * por eso todos los campos son volatile.
 */
public final class Progreso {

    public enum Estado { ESPERANDO, ESPERANDO_DATOS, CORRIENDO, TERMINADO, CANCELADO, ERROR }

    private volatile double fraccion;          // 0.0 .. 1.0
    private volatile Estado estado = Estado.ESPERANDO;
    private volatile long inicioNs;
    private volatile long finNs;
    private volatile boolean cancelado;

    public void set(double f)            { fraccion = Math.max(0, Math.min(1, f)); }
    public double getFraccion()          { return fraccion; }
    public Estado getEstado()            { return estado; }
    public void setEstado(Estado e)      { estado = e; }
    public long getInicioNs()            { return inicioNs; }
    public long getFinNs()               { return finNs; }

    public void iniciar(long ns)  { inicioNs = ns; estado = Estado.CORRIENDO; }
    public void terminar(long ns) { finNs = ns; fraccion = 1; estado = Estado.TERMINADO; }

    public void cancelar() { cancelado = true; }

    /** Los algoritmos lentos lo llaman de vez en cuando para poder detener la carrera. */
    public void verificarCancelacion() {
        if (cancelado) throw new CancellationException("Carrera detenida por el usuario");
    }
}

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Resultado global de una carrera: tiempos, memoria y ranking. */
public class ResumenCarrera {
    public final LocalDateTime fecha = LocalDateTime.now();
    public final int tamano;
    public final int objetivo;
    public final long memAntes;
    public final long memPico;
    public final long memPromedio;
    public final long memDespues;
    public final long duracionNs;
    public final boolean cancelada;
    public final List<Resultado> resultados;   // en el orden original de los algoritmos
    public final List<Resultado> ranking;      // solo los que terminaron, del más rápido al más lento

    public ResumenCarrera(int tamano, int objetivo, long memAntes, long memPico, long memPromedio,
                          long memDespues, long duracionNs, boolean cancelada, List<Resultado> resultados) {
        this.tamano = tamano;
        this.objetivo = objetivo;
        this.memAntes = memAntes;
        this.memPico = memPico;
        this.memPromedio = memPromedio;
        this.memDespues = memDespues;
        this.duracionNs = duracionNs;
        this.cancelada = cancelada;
        this.resultados = resultados;

        List<Resultado> r = new ArrayList<>();
        for (Resultado x : resultados) if (x.completado) r.add(x);
        r.sort(Comparator.comparingLong(x -> x.nanos));
        for (int i = 0; i < r.size(); i++) r.get(i).posicion = i + 1;
        this.ranking = r;
    }

    public Resultado ganador() { return ranking.isEmpty() ? null : ranking.get(0); }

    public Resultado ganador(String tipo) {
        for (Resultado r : ranking) if (r.tipo.equals(tipo)) return r;
        return null;
    }

    public Resultado masLento(String tipo) {
        Resultado ultimo = null;
        for (Resultado r : ranking) if (r.tipo.equals(tipo)) ultimo = r;
        return ultimo;
    }

    public Resultado mayorMemoria() {
        Resultado max = null;
        for (Resultado r : resultados)
            if (r.completado && (max == null || r.bytesAsignados > max.bytesAsignados)) max = r;
        return max;
    }
}

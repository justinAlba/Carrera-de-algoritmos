# Carrera de Algoritmos

Aplicación en **Java 17 (Swing)** que pone a competir en paralelo 3 algoritmos de ordenamiento
(Bubble, Insertion y Quick Sort) y 2 de búsqueda (secuencial y binaria) sobre el mismo arreglo aleatorio.

## Cómo ejecutar

Doble clic en `ejecutar.bat`, o desde la terminal:

```
javac -encoding UTF-8 -d out src\*.java
java -cp out Main                                   # interfaz gráfica
java -cp out Main --consola 1000 5000 10000 50000   # modo texto
```

## Estructura

| Archivo | Contenido |
|---|---|
| `src/Algoritmos.java` | Bubble, Insertion, Quick Sort, búsqueda secuencial y binaria (cuentan comparaciones) |
| `src/Carrera.java` | Motor paralelo: un `Thread` por algoritmo, salida simultánea con `CountDownLatch`, monitor de memoria |
| `src/VentanaCarrera.java` | Interfaz: pista con barras de progreso, tabla de resultados, resumen, ranking, historial y exportación a CSV |
| `src/Progreso.java` | Estado compartido (volatile) entre cada hilo y la interfaz |
| `src/Resultado.java`, `src/ResumenCarrera.java` | Mediciones y ranking |
| `src/GeneradorDatos.java` | Arreglo aleatorio (valores de 1 a 1,000,000) |
| `src/Formato.java` | Formato de tiempos, horas y memoria |

## Cómo cumple cada requisito

1. **Arreglo:** se genera aleatoriamente; el tamaño se elige o se escribe en la interfaz (2 a 1,000,000).
2. **Ordenamiento:** cada hilo hace `Arrays.copyOf` del **mismo** arreglo original y ordena su propia copia.
   Al final se comprueba que el resultado sea igual a `Arrays.sort` (columna *Resultado* = `[OK]`).
3. **Búsqueda:** la secuencial busca en el arreglo original (desordenado). La binaria **espera** (con un
   `CompletableFuture`) a que Quick Sort entregue su arreglo ordenado y solo entonces busca.
4. **Paralelismo:** 5 hilos. Cada uno prepara su copia, avisa que está listo y espera en la "línea de salida";
   el hilo principal da el disparo (`salida.countDown()`) y todos arrancan al mismo tiempo.
5. **Tiempo:** hora de inicio y fin (`LocalTime`, microsegundos) y duración con `System.nanoTime()`
   en tiempo total, milisegundos y nanosegundos. La copia del arreglo no se incluye en el cronómetro.
6. **Memoria:** memoria del heap antes de iniciar (tras `System.gc()`), durante (un hilo monitor la mide
   cada 2 ms: pico y promedio, más el valor en vivo) y al finalizar. Además, por algoritmo: los bytes que
   reservó su hilo (`ThreadMXBean.getCurrentThreadAllocatedBytes`) y su memoria auxiliar teórica.
7. **Interfaz:** tamaño, número buscado, tiempos, memoria, ganador general y por categoría, ranking,
   historial de carreras y vista del arreglo.

Antes de la primera carrera se hace un **calentamiento** de la JVM (3 carreras pequeñas que se descartan)
para que la carga de clases y la compilación JIT no alteren las mediciones.

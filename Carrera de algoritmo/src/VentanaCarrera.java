import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

/** Interfaz gráfica de la "Carrera de Algoritmos". */
public class VentanaCarrera extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final Color[] COLORES = {
            new Color(0xD9, 0x4F, 0x3D), new Color(0xE8, 0x9B, 0x2E), new Color(0x2E, 0xA0, 0x57),
            new Color(0x35, 0x74, 0xD0), new Color(0x8A, 0x56, 0xCF)};
    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private final JComboBox<String> cbTamano = new JComboBox<>(new String[]{"1000", "5000", "10000", "50000", "100000"});
    private final JTextField txtObjetivo = new JTextField(9);
    private final JCheckBox chkAzar = new JCheckBox("Elegir al azar (valor existente en el arreglo)", true);
    private final JButton btnIniciar = new JButton("Iniciar carrera");
    private final JButton btnDetener = new JButton("Detener");

    private final JProgressBar[] barras = new JProgressBar[Carrera.TOTAL];
    private final JLabel[] lblEstado = new JLabel[Carrera.TOTAL];

    private final DefaultTableModel modeloResultados = modelo(
            "Pos.", "Algoritmo", "Tipo", "Hora de inicio", "Hora de fin", "Tiempo total",
            "Milisegundos", "Nanosegundos", "Memoria asignada", "Memoria aux.", "Complejidad",
            "Comparaciones", "Resultado");
    private final DefaultTableModel modeloHistorial = modelo(
            "Fecha", "Tamaño", "Número", "Bubble (ms)", "Insertion (ms)", "Quick (ms)",
            "Secuencial (ms)", "Binaria (ms)", "Ganador", "Mem. pico");

    private final JLabel lblTamano = valor(), lblObjetivo = valor(), lblMemAntes = valor(), lblMemPico = valor(),
            lblMemProm = valor(), lblMemDespues = valor(), lblMemActual = valor(), lblDuracion = valor(),
            lblGanadorOrd = valor(), lblGanadorBus = valor(), lblMayorMem = valor();
    private final JLabel lblGanador = new JLabel("—");
    private final JTextArea txtRanking = new JTextArea(7, 30);
    private final JTextArea txtArreglo = new JTextArea();
    private final JLabel lblStatus = new JLabel(" Listo. Configura el tamaño y pulsa \"Iniciar carrera\".");

    private final Timer timer = new Timer(33, e -> actualizarPista());
    private Carrera carreraActual;

    public VentanaCarrera() {
        super("Carrera de Algoritmos — Búsqueda y Ordenamiento en paralelo");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(8, 8, 8, 8));

        add(crearConfiguracion(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Carrera", crearPanelCarrera());
        tabs.addTab("Historial", crearPanelHistorial());
        tabs.addTab("Arreglo", crearPanelArreglo());
        add(tabs, BorderLayout.CENTER);
        add(crearResumen(), BorderLayout.EAST);

        lblStatus.setBorder(BorderFactory.createEtchedBorder());
        add(lblStatus, BorderLayout.SOUTH);

        btnIniciar.addActionListener(e -> iniciar());
        btnDetener.addActionListener(e -> detener());
        btnDetener.setEnabled(false);
        chkAzar.addActionListener(e -> txtObjetivo.setEnabled(!chkAzar.isSelected()));
        txtObjetivo.setEnabled(false);
        cbTamano.setEditable(true);
        cbTamano.setSelectedItem("10000");

        setSize(1400, 820);
        setMinimumSize(new Dimension(1100, 650));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ------------------------------------------------------------------ construcción de la UI

    private JPanel crearConfiguracion() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        p.setBorder(new TitledBorder("Configuración"));
        p.add(new JLabel("Tamaño del arreglo:"));
        p.add(cbTamano);
        p.add(Box.createHorizontalStrut(10));
        p.add(new JLabel("Número a buscar:"));
        p.add(txtObjetivo);
        p.add(chkAzar);
        p.add(Box.createHorizontalStrut(10));
        btnIniciar.setFont(btnIniciar.getFont().deriveFont(Font.BOLD, 14f));
        p.add(btnIniciar);
        p.add(btnDetener);
        JLabel rango = new JLabel("  Valores aleatorios entre " + Formato.entero(GeneradorDatos.MIN)
                + " y " + Formato.entero(GeneradorDatos.MAX));
        rango.setForeground(Color.GRAY);
        p.add(rango);
        return p;
    }

    private JPanel crearPanelCarrera() {
        JPanel pista = new JPanel(new GridBagLayout());
        pista.setBorder(new TitledBorder("Pista de carreras (cada algoritmo corre en su propio hilo)"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < Carrera.TOTAL; i++) {
            c.gridy = i;
            c.gridx = 0; c.weightx = 0;
            JLabel nombre = new JLabel(Carrera.NOMBRES[i]);
            nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 14f));
            nombre.setForeground(COLORES[i].darker());
            nombre.setPreferredSize(new Dimension(170, 24));
            pista.add(nombre, c);

            c.gridx = 1; c.weightx = 1;
            barras[i] = new JProgressBar(0, 1000);
            barras[i].setUI(new BasicProgressBarUI());
            barras[i].setForeground(COLORES[i]);
            barras[i].setBackground(new Color(0xEE, 0xEE, 0xEE));
            barras[i].setStringPainted(true);
            barras[i].setString("0 %");
            barras[i].setPreferredSize(new Dimension(300, 26));
            pista.add(barras[i], c);

            c.gridx = 2; c.weightx = 0;
            lblEstado[i] = new JLabel("En la línea de salida");
            lblEstado[i].setPreferredSize(new Dimension(300, 24));
            pista.add(lblEstado[i], c);
        }

        JTable tabla = tabla(modeloResultados);
        int[] anchos = {38, 135, 90, 110, 110, 90, 90, 110, 105, 90, 80, 110, 430};
        for (int i = 0; i < anchos.length; i++) tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        JScrollPane sp = new JScrollPane(tabla);
        sp.setBorder(new TitledBorder("Resultados por algoritmo"));

        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(pista, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JPanel crearPanelHistorial() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(new JScrollPane(tabla(modeloHistorial)), BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton exportar = new JButton("Exportar CSV…");
        JButton limpiar = new JButton("Limpiar historial");
        exportar.addActionListener(e -> exportarCSV());
        limpiar.addActionListener(e -> modeloHistorial.setRowCount(0));
        botones.add(exportar);
        botones.add(limpiar);
        botones.add(new JLabel("  Ejecuta varias carreras con distintos tamaños para comparar cómo crecen los tiempos."));
        p.add(botones, BorderLayout.SOUTH);
        return p;
    }

    private JPanel crearPanelArreglo() {
        txtArreglo.setEditable(false);
        txtArreglo.setFont(MONO);
        txtArreglo.setLineWrap(true);
        txtArreglo.setWrapStyleWord(true);
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(txtArreglo), BorderLayout.CENTER);
        return p;
    }

    private JPanel crearResumen() {
        JPanel datos = new JPanel(new GridLayout(0, 2, 6, 3));
        fila(datos, "Tamaño del arreglo:", lblTamano);
        fila(datos, "Número buscado:", lblObjetivo);
        fila(datos, "Duración de la carrera:", lblDuracion);
        datos.add(new JLabel(" ")); datos.add(new JLabel(" "));
        fila(datos, "Memoria antes de iniciar:", lblMemAntes);
        fila(datos, "Memoria en este momento:", lblMemActual);
        fila(datos, "Memoria durante (pico):", lblMemPico);
        fila(datos, "Memoria durante (promedio):", lblMemProm);
        fila(datos, "Memoria al finalizar:", lblMemDespues);
        fila(datos, "Algoritmo con más memoria:", lblMayorMem);
        datos.add(new JLabel(" ")); datos.add(new JLabel(" "));
        fila(datos, "Ordenamiento más rápido:", lblGanadorOrd);
        fila(datos, "Búsqueda más rápida:", lblGanadorBus);

        JPanel ganador = new JPanel(new BorderLayout());
        ganador.setBorder(new TitledBorder("Algoritmo ganador"));
        lblGanador.setFont(lblGanador.getFont().deriveFont(Font.BOLD, 22f));
        lblGanador.setForeground(new Color(0x1B, 0x7A, 0x3E));
        lblGanador.setHorizontalAlignment(SwingConstants.CENTER);
        ganador.add(lblGanador);

        txtRanking.setEditable(false);
        txtRanking.setFont(MONO);
        JScrollPane rk = new JScrollPane(txtRanking);
        rk.setBorder(new TitledBorder("Ranking de velocidad"));

        JPanel arriba = new JPanel(new BorderLayout(4, 4));
        arriba.setBorder(new TitledBorder("Resumen"));
        arriba.add(datos, BorderLayout.CENTER);

        ganador.setPreferredSize(new Dimension(0, 110));
        JPanel norte = new JPanel(new BorderLayout(6, 6));
        norte.add(arriba, BorderLayout.NORTH);
        norte.add(ganador, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(norte, BorderLayout.NORTH);
        p.add(rk, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(400, 0));
        return p;
    }

    // ------------------------------------------------------------------ lógica

    private void iniciar() {
        int n;
        try {
            String s = String.valueOf(cbTamano.getEditor().getItem()).replaceAll("[,._ ]", "").trim();
            n = Integer.parseInt(s);
        } catch (NumberFormatException e) {
            error("El tamaño del arreglo debe ser un número entero.");
            return;
        }
        if (n < 2 || n > 1_000_000) {
            error("El tamaño debe estar entre 2 y 1,000,000 elementos.");
            return;
        }
        if (n > 100_000 && JOptionPane.showConfirmDialog(this,
                "Con " + Formato.entero(n) + " elementos Bubble Sort e Insertion Sort (O(n²)) pueden tardar varios minutos.\n¿Continuar?",
                "Arreglo grande", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        Integer manual = null;
        if (!chkAzar.isSelected()) {
            try {
                manual = Integer.parseInt(txtObjetivo.getText().replaceAll("[,._ ]", "").trim());
            } catch (NumberFormatException e) {
                error("Escribe un número entero a buscar o marca \"Elegir al azar\".");
                return;
            }
        }
        final Integer objetivoManual = manual;

        limpiarResultados();
        lblTamano.setText(Formato.entero(n));
        Carrera carrera = new Carrera();
        carreraActual = carrera;
        btnIniciar.setEnabled(false);
        btnDetener.setEnabled(true);
        cbTamano.setEnabled(false);
        lblStatus.setText(" Generando arreglo y preparando hilos…");
        timer.start();

        new SwingWorker<ResumenCarrera, Void>() {
            int[] datos;

            @Override
            protected ResumenCarrera doInBackground() throws Exception {
                Carrera.calentar();   // solo la primera vez (carga de clases / JIT)
                datos = GeneradorDatos.generar(n);
                int objetivo = objetivoManual != null ? objetivoManual : GeneradorDatos.elegirObjetivo(datos);
                SwingUtilities.invokeLater(() -> {
                    lblObjetivo.setText(Formato.entero(objetivo));
                    lblStatus.setText(" ¡Carrera en curso! " + Carrera.TOTAL + " hilos corriendo en paralelo…");
                });
                return carrera.ejecutar(datos, objetivo);
            }

            @Override
            protected void done() {
                timer.stop();
                actualizarPista();
                btnIniciar.setEnabled(true);
                btnDetener.setEnabled(false);
                cbTamano.setEnabled(true);
                try {
                    ResumenCarrera r = get();
                    mostrarResultados(r);
                    mostrarArreglo(datos, r.objetivo);
                    lblStatus.setText(r.cancelada ? " Carrera detenida por el usuario."
                            : " Carrera terminada en " + Formato.tiempo(r.duracionNs) + ". Todos los resultados fueron verificados.");
                } catch (Exception ex) {
                    error("Ocurrió un error: " + ex.getMessage());
                    lblStatus.setText(" Error.");
                }
            }
        }.execute();
    }

    private void detener() {
        if (carreraActual != null) carreraActual.cancelar();
        btnDetener.setEnabled(false);
        lblStatus.setText(" Deteniendo…");
    }

    private void actualizarPista() {
        Carrera c = carreraActual;
        if (c == null) return;
        long ahora = System.nanoTime();
        for (int i = 0; i < Carrera.TOTAL; i++) {
            Progreso p = c.getProgreso(i);
            double f = p.getFraccion();
            barras[i].setValue((int) Math.round(f * 1000));
            barras[i].setString(String.format("%.1f %%", f * 100));
            lblEstado[i].setText(switch (p.getEstado()) {
                case ESPERANDO -> "En la línea de salida";
                case ESPERANDO_DATOS -> "Esperando arreglo ordenado de Quick Sort…";
                case CORRIENDO -> "Corriendo…  " + Formato.tiempo(ahora - p.getInicioNs());
                case TERMINADO -> "Llegó a la meta:  " + Formato.tiempo(p.getFinNs() - p.getInicioNs());
                case CANCELADO -> "Detenido";
                case ERROR -> "Error";
            });
        }
        lblMemActual.setText(Formato.bytes(c.getMemoriaActual()));
    }

    private void mostrarResultados(ResumenCarrera r) {
        modeloResultados.setRowCount(0);
        for (Resultado x : r.ranking) agregarFila(x);
        for (Resultado x : r.resultados) if (!x.completado) agregarFila(x);

        lblDuracion.setText(Formato.tiempo(r.duracionNs));
        lblMemAntes.setText(Formato.bytes(r.memAntes));
        lblMemPico.setText(Formato.bytes(r.memPico));
        lblMemProm.setText(Formato.bytes(r.memPromedio));
        lblMemDespues.setText(Formato.bytes(r.memDespues));

        Resultado g = r.ganador();
        lblGanador.setText(g == null ? "—" : "<html><center>" + g.algoritmo + "<br><small>"
                + Formato.tiempo(g.nanos) + "</small></center></html>");
        Resultado go = r.ganador(Carrera.ORDENAMIENTO), gb = r.ganador(Carrera.BUSQUEDA), mm = r.mayorMemoria();
        lblGanadorOrd.setText(go == null ? "—" : go.algoritmo + " (" + Formato.tiempo(go.nanos) + ")");
        lblGanadorBus.setText(gb == null ? "—" : gb.algoritmo + " (" + Formato.tiempo(gb.nanos) + ")");
        lblMayorMem.setText(mm == null ? "—" : mm.algoritmo + " (" + Formato.bytes(mm.bytesAsignados) + ")");

        StringBuilder sb = new StringBuilder();
        for (Resultado x : r.ranking) {
            sb.append(String.format("%d°  %-20s %14s%n", x.posicion, x.algoritmo, Formato.tiempo(x.nanos)));
            lblEstado[x.indice].setText(x.posicion + "° lugar  —  " + Formato.tiempo(x.nanos));
        }
        if (r.ranking.size() > 1) {
            Resultado ultimo = r.ranking.get(r.ranking.size() - 1);
            sb.append(String.format("%n%s fue %,.0f veces más rápido%nque %s.",
                    g.algoritmo, (double) ultimo.nanos / Math.max(1, g.nanos), ultimo.algoritmo));
        }
        txtRanking.setText(sb.toString());
        txtRanking.setCaretPosition(0);

        String[] ms = new String[Carrera.TOTAL];
        for (Resultado x : r.resultados) ms[x.indice] = x.completado ? Formato.ms(x.nanos) : "—";
        modeloHistorial.addRow(new Object[]{
                r.fecha.format(DateTimeFormatter.ofPattern("HH:mm:ss")), Formato.entero(r.tamano), Formato.entero(r.objetivo),
                ms[0], ms[1], ms[2], ms[3], ms[4], g == null ? "—" : g.algoritmo, Formato.bytes(r.memPico)});
    }

    private void agregarFila(Resultado x) {
        modeloResultados.addRow(new Object[]{
                x.completado ? x.posicion + "°" : "—", x.algoritmo, x.tipo, Formato.hora(x.inicio), Formato.hora(x.fin),
                Formato.tiempo(x.nanos), Formato.ms(x.nanos), Formato.ns(x.nanos), Formato.bytes(x.bytesAsignados),
                x.memoriaAuxiliar, x.complejidadTiempo, Formato.entero(x.comparaciones),
                (x.completado ? (x.correcto ? "[OK] " : "[FALLA] ") : "") + x.detalle});
    }

    private void mostrarArreglo(int[] datos, int objetivo) {
        int[] ordenado = datos.clone();
        Arrays.sort(ordenado);
        int k = Math.min(200, datos.length);
        StringBuilder sb = new StringBuilder();
        sb.append("Tamaño: ").append(Formato.entero(datos.length)).append(" elementos   |   Número buscado: ")
                .append(Formato.entero(objetivo)).append("\n\n");
        sb.append("Primeros ").append(k).append(" elementos del arreglo ORIGINAL (desordenado):\n");
        for (int i = 0; i < k; i++) sb.append(datos[i]).append(i < k - 1 ? ", " : "\n\n");
        sb.append("Primeros ").append(k).append(" elementos del arreglo ORDENADO:\n");
        for (int i = 0; i < k; i++) sb.append(ordenado[i]).append(i < k - 1 ? ", " : "\n\n");
        sb.append("Mínimo: ").append(ordenado[0]).append("   Máximo: ").append(ordenado[ordenado.length - 1]);
        txtArreglo.setText(sb.toString());
        txtArreglo.setCaretPosition(0);
    }

    private void limpiarResultados() {
        modeloResultados.setRowCount(0);
        for (JLabel l : new JLabel[]{lblTamano, lblObjetivo, lblMemAntes, lblMemPico, lblMemProm, lblMemDespues,
                lblDuracion, lblGanadorOrd, lblGanadorBus, lblMayorMem}) l.setText("—");
        lblGanador.setText("…");
        txtRanking.setText("");
        for (int i = 0; i < Carrera.TOTAL; i++) {
            barras[i].setValue(0);
            barras[i].setString("0 %");
            lblEstado[i].setText("En la línea de salida");
        }
    }

    private void exportarCSV() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("resultados_carrera.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter pw = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            pw.print('﻿');   // BOM para que Excel lea bien los acentos
            for (int c = 0; c < modeloHistorial.getColumnCount(); c++)
                pw.print((c > 0 ? ";" : "") + modeloHistorial.getColumnName(c));
            pw.println();
            for (int f = 0; f < modeloHistorial.getRowCount(); f++) {
                for (int c = 0; c < modeloHistorial.getColumnCount(); c++)
                    pw.print((c > 0 ? ";" : "") + modeloHistorial.getValueAt(f, c));
                pw.println();
            }
            lblStatus.setText(" Historial exportado a " + fc.getSelectedFile().getAbsolutePath());
        } catch (IOException e) {
            error("No se pudo guardar: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static JTable tabla(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(24);
        t.getTableHeader().setFont(t.getTableHeader().getFont().deriveFont(Font.BOLD));
        DefaultTableCellRenderer centro = new DefaultTableCellRenderer();
        centro.setHorizontalAlignment(SwingConstants.CENTER);
        t.setDefaultRenderer(Object.class, centro);
        return t;
    }

    private static JLabel valor() {
        JLabel l = new JLabel("—");
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        return l;
    }

    private static void fila(JPanel p, String etiqueta, JLabel valor) {
        p.add(new JLabel(etiqueta));
        p.add(valor);
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Carrera de Algoritmos", JOptionPane.ERROR_MESSAGE);
    }
}

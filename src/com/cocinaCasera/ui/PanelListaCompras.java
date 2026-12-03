package com.cocinaCasera.ui;

import com.cocinaCasera.dao.InventarioDAO;
import com.cocinaCasera.dao.SuministroDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


/**
 * Planificador de adquisiciones (requerimiento 7): el usuario indica cuántas porciones quiere
 * preparar de cada receta y el sistema calcula qué ingredientes faltan y en qué cantidad.
 */
public class PanelListaCompras extends JPanel {

    private static final int COL_PORCIONES = 3;

    private final DefaultTableModel modeloRecetas = new DefaultTableModel(
        new Object[]{"ID", "Receta", "Porciones base", "Porciones a preparar"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c == COL_PORCIONES; }
        @Override public Class<?> getColumnClass(int c) { return c == COL_PORCIONES || c == 0 || c == 2 ? Integer.class : String.class; }
    };
    private final DefaultTableModel modeloCompras = new DefaultTableModel(
        new Object[]{"Ingrediente", "Necesario", "Disponible (vigente)", "Faltante", "Estado"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tablaRecetas = new JTable(modeloRecetas);
    private final JTable tablaCompras = new JTable(modeloCompras);
    private final JLabel lblResumen = new JLabel("Escribe cuántas porciones quieres de cada receta y pulsa «Calcular compras».");
    private String ultimaLista = "";

    public PanelListaCompras() {
        setLayout(new BorderLayout(18, 18));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel titulo = new JLabel("Planificador de Adquisiciones (Lista de Compras)");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 25));
        titulo.setForeground(new Color(15, 23, 42));
        add(titulo, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        tablaRecetas.setRowHeight(27);
        tablaRecetas.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tablaRecetas.getColumnModel().getColumn(0).setPreferredWidth(40);
        tablaRecetas.getColumnModel().getColumn(1).setPreferredWidth(320);
        JScrollPane spRecetas = new JScrollPane(tablaRecetas);
        spRecetas.setBorder(BorderFactory.createTitledBorder("1) Recetas que quieres preparar"));

        tablaCompras.setRowHeight(27);
        tablaCompras.setDefaultRenderer(Object.class, new ColorFaltante());
        JScrollPane spCompras = new JScrollPane(tablaCompras);
        spCompras.setBorder(BorderFactory.createTitledBorder("2) Lo que hay que comprar"));

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spRecetas, spCompras);
        division.setResizeWeight(0.4);
        division.setBorder(null);
        card.add(division, BorderLayout.CENTER);

        lblResumen.setFont(new Font("Segoe UI", Font.BOLD, 13));
        card.add(lblResumen, BorderLayout.NORTH);

        JButton calcular = new JButton("Calcular compras");
        calcular.addActionListener(e -> calcular());
        JButton limpiar = new JButton("Limpiar");
        limpiar.addActionListener(e -> limpiar());
        JButton copiar = new JButton("Copiar lista");
        copiar.addActionListener(e -> copiar());
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.setOpaque(false);
        sur.add(limpiar);
        sur.add(copiar);
        sur.add(calcular);
        card.add(sur, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    /** Recarga las recetas activas conservando las porciones que ya se habían escrito. */
    public final void actualizar() {
        try {
            Map<Integer, Object> previas = new HashMap<>();
            for (int i = 0; i < modeloRecetas.getRowCount(); i++) {
                previas.put((Integer) modeloRecetas.getValueAt(i, 0), modeloRecetas.getValueAt(i, COL_PORCIONES));
            }
            modeloRecetas.setRowCount(0);
            for (InventarioDAO.Receta r : new InventarioDAO().recetas()) {
                modeloRecetas.addRow(new Object[]{r.id, r.nombre, r.porciones, previas.getOrDefault(r.id, 0)});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar las recetas: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void calcular() {
        if (tablaRecetas.isEditing()) tablaRecetas.getCellEditor().stopCellEditing();
        Map<Integer, Integer> pedido = new LinkedHashMap<>();
        for (int i = 0; i < modeloRecetas.getRowCount(); i++) {
            Object v = modeloRecetas.getValueAt(i, COL_PORCIONES);
            int porciones = v instanceof Number ? ((Number) v).intValue() : 0;
            if (porciones > 0) pedido.put((Integer) modeloRecetas.getValueAt(i, 0), porciones);
        }
        if (pedido.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe al menos una receta con porciones mayores que cero.",
                    "Sin recetas", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            List<SuministroDAO.LineaCompra> lineas = new SuministroDAO().calcularCompras(pedido);
            modeloCompras.setRowCount(0);
            StringBuilder lista = new StringBuilder("Lista de compras:\n");
            int porComprar = 0;
            for (SuministroDAO.LineaCompra l : lineas) {
                boolean falta = l.faltante.signum() > 0;
                modeloCompras.addRow(new Object[]{l.ingrediente, cant(l.necesario, l.unidad), cant(l.disponible, l.unidad),
                        cant(l.faltante, l.unidad), falta ? "Comprar" : "Suficiente"});
                if (falta) {
                    porComprar++;
                    lista.append("- ").append(l.ingrediente).append(": ").append(cant(l.faltante, l.unidad)).append('\n');
                }
            }
            ultimaLista = porComprar == 0 ? "" : lista.toString();
            lblResumen.setText(porComprar == 0
                    ? "Tienes todo lo necesario para " + pedido.size() + " receta(s)."
                    : "Faltan " + porComprar + " ingrediente(s) para preparar " + pedido.size() + " receta(s).");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudo calcular la compra: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiar() {
        if (tablaRecetas.isEditing()) tablaRecetas.getCellEditor().cancelCellEditing();
        for (int i = 0; i < modeloRecetas.getRowCount(); i++) modeloRecetas.setValueAt(0, i, COL_PORCIONES);
        modeloCompras.setRowCount(0);
        ultimaLista = "";
        lblResumen.setText("Escribe cuántas porciones quieres de cada receta y pulsa «Calcular compras».");
    }

    private void copiar() {
        if (ultimaLista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay faltantes que copiar. Calcula primero la compra.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(ultimaLista), null);
        JOptionPane.showMessageDialog(this, "Lista copiada al portapapeles.");
    }

    private static String cant(BigDecimal v, String unidad) {
        return v.stripTrailingZeros().toPlainString() + " " + unidad;
    }

    /** Resalta en rojo claro los ingredientes que hay que comprar. */
    private static class ColorFaltante extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
            if (!sel) {
                boolean comprar = "Comprar".equals(t.getModel().getValueAt(t.convertRowIndexToModel(fila), 4));
                c.setBackground(comprar ? new Color(254, 226, 226) : Color.WHITE);
                c.setForeground(Color.BLACK);
            }
            return c;
        }
    }
}

package com.cocinaCasera.ui;

import com.cocinaCasera.dao.InventarioDAO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Historial real consultado desde transaccion y detalle_transaccion. */
public class PanelHistorialTransaccion extends JPanel {
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID", "Movimiento", "Concepto", "Cantidad / detalle", "Fecha y hora"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final InventarioDAO dao = new InventarioDAO();

    public PanelHistorialTransaccion() {
        setLayout(new BorderLayout(18, 18));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel titulo = new JLabel("Historial de Transacciones y Movimientos");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 25));
        add(titulo, BorderLayout.NORTH);

        tabla.setRowHeight(29);
        tabla.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(320);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        card.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JButton actualizar = new JButton("Actualizar historial");
        actualizar.addActionListener(e -> actualizar());
        JButton eliminar = new JButton("Eliminar seleccionados");
        eliminar.addActionListener(e -> eliminarSeleccionados());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(eliminar);
        botones.add(actualizar);
        card.add(botones, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        actualizar();
    }

    public final void actualizar() {
        try {
            modelo.setRowCount(0);
            for (Object[] fila : dao.historial()) {
                modelo.addRow(fila);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo consultar el historial: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarSeleccionados() {
        int[] filasSeleccionadas = tabla.getSelectedRows();
        if (filasSeleccionadas.length == 0) {
            JOptionPane.showMessageDialog(this, "Selecciona uno o más movimientos para eliminar.",
                    "Sin selección", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirmacion = JOptionPane.showConfirmDialog(this,
                "Se eliminarán " + filasSeleccionadas.length
                + " movimiento(s) del historial. El stock no cambiará.\n"
                + "Esta acción no se puede deshacer. ¿Deseas continuar?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        List<Long> ids = new ArrayList<>();
        for (int fila : filasSeleccionadas) {
            int filaModelo = tabla.convertRowIndexToModel(fila);
            ids.add(((Number) modelo.getValueAt(filaModelo, 0)).longValue());
        }

        try {
            dao.eliminarDelHistorial(ids);
            actualizar();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudieron eliminar los movimientos del historial: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }
}

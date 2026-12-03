package com.cocinaCasera.ui;

import com.cocinaCasera.dao.CaducidadDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Alertas de caducidad (requerimiento 6): lotes ya vencidos y lotes que vencen pronto.
 * Permite registrar como merma los lotes vencidos para que el desperdicio quede documentado.
 */
public class PanelAlertasCaducidad extends JPanel {

    private final DefaultTableModel modelo = new DefaultTableModel(
        new Object[]{"Estado", "Ingrediente", "Cantidad", "Caducidad", "Días restantes", "Lote"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final JSpinner spDias = new JSpinner(new SpinnerNumberModel(7, 1, 365, 1));
    private final JLabel lblResumen = new JLabel(" ");
    private final JButton btnMerma = new JButton("Registrar merma de lotes vencidos");

    public PanelAlertasCaducidad() {
        setLayout(new BorderLayout(18, 18));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel titulo = new JLabel("Alertas de Caducidad");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 25));
        titulo.setForeground(new Color(15, 23, 42));
        add(titulo, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Avisar lotes que vencen en los próximos"));
        filtros.add(spDias);
        filtros.add(new JLabel("días"));
        JButton actualizar = new JButton("Actualizar");
        actualizar.addActionListener(e -> actualizar());
        filtros.add(actualizar);
        JPanel arriba = new JPanel(new BorderLayout(4, 6));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        lblResumen.setFont(new Font("Segoe UI", Font.BOLD, 13));
        arriba.add(lblResumen, BorderLayout.SOUTH);
        card.add(arriba, BorderLayout.NORTH);

        tabla.setRowHeight(27);
        tabla.setDefaultRenderer(Object.class, new ColorPorEstado());
        card.add(new JScrollPane(tabla), BorderLayout.CENTER);

        btnMerma.addActionListener(e -> registrarMerma());
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.setOpaque(false);
        sur.add(btnMerma);
        card.add(sur, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    /** Consulta de nuevo los lotes vencidos y por vencer. */
    public final void actualizar() {
        try {
            int dias = (Integer) spDias.getValue();
            List<CaducidadDAO.LoteAlerta> alertas = new CaducidadDAO().alertas(dias);
            modelo.setRowCount(0);
            int vencidos = 0, proximos = 0;
            for (CaducidadDAO.LoteAlerta a : alertas) {
                if (a.vencido()) vencidos++; else proximos++;
                String estado = a.vencido() ? "VENCIDO" : (a.diasRestantes == 0 ? "Vence hoy" : "Por caducar");
                modelo.addRow(new Object[]{estado, a.ingrediente,
                        a.cantidad.stripTrailingZeros().toPlainString() + " " + a.unidad,
                        a.fechaCaducidad.toString(),
                        a.vencido() ? "Venció hace " + (-a.diasRestantes) + " d" : a.diasRestantes,
                        a.idLote});
            }
            lblResumen.setText(alertas.isEmpty()
                    ? "Sin alertas: no hay lotes vencidos ni por vencer en " + dias + " días."
                    : vencidos + " lote(s) vencido(s) · " + proximos + " lote(s) por caducar en " + dias + " días");
            btnMerma.setEnabled(vencidos > 0);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudieron consultar las alertas: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registrarMerma() {
        int ok = JOptionPane.showConfirmDialog(this,
            "Los lotes vencidos con existencia se registrarán como MERMA y su cantidad quedará en 0.\n¿Continuar?",
            "Registrar merma por caducidad", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            int n = new CaducidadDAO().registrarMermaVencidos();
            JOptionPane.showMessageDialog(this, n + " lote(s) vencido(s) registrado(s) como merma.");
            actualizar();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudo registrar la merma: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Pinta la fila de rojo si está vencida y de amarillo si está por caducar. */
    private static class ColorPorEstado extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
            if (!sel) {
                String estado = String.valueOf(t.getModel().getValueAt(t.convertRowIndexToModel(fila), 0));
                c.setBackground("VENCIDO".equals(estado) ? new Color(254, 226, 226) : new Color(254, 243, 199));
                c.setForeground(Color.BLACK);
            }
            return c;
        }
    }
}

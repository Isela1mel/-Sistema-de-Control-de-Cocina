package com.cocinaCasera.ui;

import com.cocinaCasera.dao.SuministroDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;

/**
 * Reporte de suministro (requerimiento 4): cuántas preparaciones de cada receta alcanzan con el
 * stock vigente, con mínimo, mediana y máximo, y el desglose por receta e ingrediente.
 */
public class PanelReporteSuministro extends JPanel {

    private final JLabel lblDisponibles = new JLabel("-");
    private final JLabel lblMinimo = new JLabel("-");
    private final JLabel lblMediana = new JLabel("-");
    private final JLabel lblMaximo = new JLabel("-");

    private final DefaultTableModel modeloRecetas = new DefaultTableModel(
        new Object[]{"Receta", "Porciones base", "Preparaciones posibles", "Porciones posibles", "Ingrediente limitante"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modeloDesglose = new DefaultTableModel(
        new Object[]{"Receta", "Ingrediente", "Por preparación", "Disponible (vigente)", "Alcanza para", "Limitante"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public PanelReporteSuministro() {
        setLayout(new BorderLayout(18, 18));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel titulo = new JLabel("Reporte de Suministro de Recetas");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 25));
        titulo.setForeground(new Color(15, 23, 42));
        add(titulo, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel norte = new JPanel(new BorderLayout(8, 8));
        norte.setOpaque(false);
        JPanel tarjetas = new JPanel(new GridLayout(1, 4, 12, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(tarjeta("Recetas disponibles", lblDisponibles));
        tarjetas.add(tarjeta("Mínimo (preparaciones)", lblMinimo));
        tarjetas.add(tarjeta("Mediana (preparaciones)", lblMediana));
        tarjetas.add(tarjeta("Máximo (preparaciones)", lblMaximo));
        norte.add(tarjetas, BorderLayout.CENTER);
        JLabel nota = new JLabel("<html>Preparaciones posibles = MIN( piso( stock vigente / cantidad requerida ) ) "
            + "según el insumo limitante. Los lotes vencidos no se cuentan.</html>");
        nota.setForeground(new Color(71, 85, 105));
        norte.add(nota, BorderLayout.SOUTH);
        card.add(norte, BorderLayout.NORTH);

        JTable tablaRecetas = new JTable(modeloRecetas);
        tablaRecetas.setRowHeight(26);
        JScrollPane spRecetas = new JScrollPane(tablaRecetas);
        spRecetas.setBorder(BorderFactory.createTitledBorder("Por receta"));

        JTable tablaDesglose = new JTable(modeloDesglose);
        tablaDesglose.setRowHeight(26);
        JScrollPane spDesglose = new JScrollPane(tablaDesglose);
        spDesglose.setBorder(BorderFactory.createTitledBorder("Desglose por receta e ingrediente"));

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spRecetas, spDesglose);
        division.setResizeWeight(0.45);
        division.setBorder(null);
        card.add(division, BorderLayout.CENTER);

        JButton actualizar = new JButton("Actualizar reporte");
        actualizar.addActionListener(e -> actualizar());
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.setOpaque(false);
        sur.add(actualizar);
        card.add(sur, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
    }

    /** Recalcula el reporte con el stock actual de MySQL. */
    public final void actualizar() {
        try {
            SuministroDAO.Reporte rep = new SuministroDAO().reporteSuministro();
            modeloRecetas.setRowCount(0);
            modeloDesglose.setRowCount(0);
            for (SuministroDAO.ResumenReceta r : rep.recetas) {
                modeloRecetas.addRow(new Object[]{r.nombre, r.porcionesBase, r.preparaciones, r.porciones(),
                        r.preparaciones == 0 && r.limitante != null ? r.limitante + " (sin stock)" : r.limitante});
                for (SuministroDAO.Linea l : r.lineas) {
                    boolean limita = l.preparaciones != null && l.preparaciones == r.preparaciones;
                    modeloDesglose.addRow(new Object[]{r.nombre, l.ingrediente,
                            cant(l.requerida) + " " + l.unidad, cant(l.disponible) + " " + l.unidad,
                            l.preparaciones == null ? "Sin límite" : l.preparaciones + " preparaciones",
                            limita ? "◄ limitante" : ""});
                }
            }
            lblDisponibles.setText(rep.recetasDisponibles + " de " + rep.recetas.size());
            lblMinimo.setText(String.valueOf(rep.minimo));
            lblMaximo.setText(String.valueOf(rep.maximo));
            lblMediana.setText(rep.mediana == Math.floor(rep.mediana)
                    ? String.valueOf((long) rep.mediana) : String.format("%.1f", rep.mediana));
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudo generar el reporte: " + e.getMessage(),
                    "MySQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String cant(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }

    private static JPanel tarjeta(String descripcion, JLabel valor) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(new Color(241, 245, 249));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, new Color(37, 99, 235)),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        valor.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valor.setForeground(new Color(15, 23, 42));
        JLabel d = new JLabel(descripcion);
        d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        d.setForeground(new Color(71, 85, 105));
        p.add(valor, BorderLayout.CENTER);
        p.add(d, BorderLayout.SOUTH);
        return p;
    }
}

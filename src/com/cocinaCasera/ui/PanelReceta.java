package com.cocinaCasera.ui;

import javax.swing.*;
import com.cocinaCasera.dao.InventarioDAO;
import com.cocinaCasera.dao.RecetaImagenDAO;   // [NUEVO]
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Formulario 2: Alta de Recetas con múltiples ingredientes, pasos y botón de limpiar.
 */
public class PanelReceta extends JPanel {

    private DefaultTableModel modeloTablaIngredientes;
    private JTextField txtNombreReceta;
    private JTextField txtCantidadReq;
    private JTextField txtPorciones;
    private JTextArea txtPasos;
    private JTable tablaIngredientes;
    private Consumer<DatosReceta> onGuardarEdicion;
    private Runnable onCancelarEdicion;
    private JComboBox<String> comboIngredientes;   // [NUEVO] para recargar los ingredientes
    private JTextField txtImagen;                  // [NUEVO] imagen elegida (opcional)
    private String rutaImagen;                     // [NUEVO]
    private static final String PLACEHOLDER_NOMBRE = "Ej. Hot Cakes Tradicionales";   // [NUEVO]
    private static final String SIN_IMAGEN = "Sin imagen"; // [NUEVO]

    public PanelReceta() {
        this(false, null, null);
    }

    private PanelReceta(boolean modoEdicion, Consumer<DatosReceta> onGuardarEdicion, Runnable onCancelarEdicion) {
        this.onGuardarEdicion = onGuardarEdicion;
        this.onCancelarEdicion = onCancelarEdicion;
        setLayout(new BorderLayout(20, 20));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JLabel lblTitulo = new JLabel(modoEdicion ? "Formulario: Modificar Receta" : "Formulario: Alta de Receta y Múltiples Insumos");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 26));
        lblTitulo.setForeground(new Color(15, 23, 42));
        lblTitulo.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, new Color(37, 99, 235)));

        JPanel pnlNorte = new JPanel(new BorderLayout());
        pnlNorte.setOpaque(false);
        pnlNorte.add(lblTitulo, BorderLayout.WEST);
        add(pnlNorte, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(15, 15));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 5, 0, 0, new Color(37, 99, 235)),
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        // Panel Superior: Nombre y Selección de Insumos
        JPanel pnlDatos = new JPanel(new GridBagLayout());
        pnlDatos.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel lbl1 = new JLabel("Nombre Receta:");
        lbl1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pnlDatos.add(lbl1, gbc);

        gbc.gridx = 1; gbc.gridwidth = 3;
        txtNombreReceta = new JTextField("Ej. Hot Cakes Tradicionales", 25);
        txtNombreReceta.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtNombreReceta.addFocusListener(new java.awt.event.FocusAdapter() {   // [NUEVO] el ejemplo se borra al escribir
            @Override public void focusGained(java.awt.event.FocusEvent fe) {
                if (PLACEHOLDER_NOMBRE.equals(txtNombreReceta.getText())) txtNombreReceta.setText("");
            }
        });
        pnlDatos.add(txtNombreReceta, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        JLabel lbl2 = new JLabel("Seleccionar Insumo:");
        lbl2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pnlDatos.add(lbl2, gbc);

        gbc.gridx = 1;
        JComboBox<String> comboIngredientes = new JComboBox<>();
        this.comboIngredientes = comboIngredientes;   // [NUEVO]
        try { for (InventarioDAO.Ingrediente ing : new InventarioDAO().ingredientes()) comboIngredientes.addItem(ing.id + " - " + ing.nombre + " (" + ing.unidad + ")"); }
        catch (SQLException ex) { JOptionPane.showMessageDialog(this, "No se pudieron cargar ingredientes: " + ex.getMessage()); }
        AutoCompletarCombo.instalar(comboIngredientes);   // [NUEVO] RF-01: escribe para buscar el ingrediente
        comboIngredientes.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        pnlDatos.add(comboIngredientes, gbc);

        gbc.gridx = 2;
        JLabel lbl3 = new JLabel("Cant. Requerida:");
        lbl3.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pnlDatos.add(lbl3, gbc);

        gbc.gridx = 3;
        txtCantidadReq = new JTextField("250", 8);
        txtCantidadReq.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        pnlDatos.add(txtCantidadReq, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        JLabel lblPorciones = new JLabel("Porciones Máx.:");
        lblPorciones.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pnlDatos.add(lblPorciones, gbc);

        gbc.gridx = 1;
        txtPorciones = new JTextField("3", 8);
        txtPorciones.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        pnlDatos.add(txtPorciones, gbc);

        JButton btnAddIngrediente = new JButton("Añadir a la Receta");
        btnAddIngrediente.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAddIngrediente.setBackground(new Color(22, 163, 74));
        btnAddIngrediente.setFocusPainted(false);
        btnAddIngrediente.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnQuitarIngrediente = new JButton("Quitar Insumo");
        btnQuitarIngrediente.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnQuitarIngrediente.setFocusPainted(false);
        btnQuitarIngrediente.setCursor(new Cursor(Cursor.HAND_CURSOR));

        gbc.gridx = 3; gbc.gridy = 2;
        pnlDatos.add(btnAddIngrediente, gbc);
        gbc.gridx = 2;
        pnlDatos.add(btnQuitarIngrediente, gbc);

        // [NUEVO] Imagen de la receta (opcional)
        gbc.gridx = 0; gbc.gridy = 3;
        JLabel lblImagen = new JLabel("Imagen (opcional):");
        lblImagen.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pnlDatos.add(lblImagen, gbc);
        gbc.gridx = 1;
        txtImagen = new JTextField(SIN_IMAGEN, 25);
        txtImagen.setEditable(false);
        pnlDatos.add(txtImagen, gbc);
        JButton btnElegirImagen = new JButton("Elegir imagen...");
        btnElegirImagen.addActionListener(ev -> {
            String ruta = SelectorImagenReceta.elegir(this);
            if (ruta != null) { rutaImagen = ruta; txtImagen.setText(ruta); }
        });
        gbc.gridx = 2;
        pnlDatos.add(btnElegirImagen, gbc);
        JButton btnQuitarImagen = new JButton("Quitar imagen");
        btnQuitarImagen.addActionListener(ev -> limpiarImagen());
        gbc.gridx = 3;
        pnlDatos.add(btnQuitarImagen, gbc);

        // Panel Central: Tabla y Pasos
        JPanel pnlCentroSplit = new JPanel(new GridLayout(2, 1, 10, 10));
        pnlCentroSplit.setOpaque(false);

        String[] columnasTabla = {"ID Insumo", "Ingrediente", "Cantidad Requerida"};
        modeloTablaIngredientes = new DefaultTableModel(columnasTabla, 0);
        tablaIngredientes = new JTable(modeloTablaIngredientes);
        tablaIngredientes.setRowHeight(26);

        JScrollPane scrollTabla = new JScrollPane(tablaIngredientes);
        scrollTabla.setBorder(BorderFactory.createTitledBorder("Ingredientes Asociados a la Receta"));

        txtPasos = new JTextArea("1. Mezclar ingredientes.\n2. Cocinar en sartén.", 3, 20);
        txtPasos.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JScrollPane scrollPasos = new JScrollPane(txtPasos);
        scrollPasos.setBorder(BorderFactory.createTitledBorder("Pasos de Preparación / Instrucciones del Platillo"));

        pnlCentroSplit.add(scrollTabla);
        pnlCentroSplit.add(scrollPasos);

        JPanel pnlContenedorForm = new JPanel(new BorderLayout(10, 10));
        pnlContenedorForm.setOpaque(false);
        pnlContenedorForm.add(pnlDatos, BorderLayout.NORTH);
        pnlContenedorForm.add(pnlCentroSplit, BorderLayout.CENTER);

        card.add(pnlContenedorForm, BorderLayout.CENTER);

        // Panel inferior con botones (Limpiar y Guardar)
        JPanel pnlSur = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlSur.setOpaque(false);

        JButton btnLimpiarReceta = new JButton(modoEdicion ? "Cancelar" : "Limpiar Todo");
        btnLimpiarReceta.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLimpiarReceta.setBackground(new Color(203, 213, 225));
        btnLimpiarReceta.setForeground(new Color(15, 23, 42));
        btnLimpiarReceta.setFocusPainted(false);
        btnLimpiarReceta.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnGuardarReceta = new JButton(modoEdicion ? "Guardar Cambios" : "Registrar Receta Completa");
        btnGuardarReceta.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGuardarReceta.setBackground(new Color(37, 99, 235));
        btnGuardarReceta.setFocusPainted(false);
        btnGuardarReceta.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlSur.add(btnLimpiarReceta);
        pnlSur.add(btnGuardarReceta);
        card.add(pnlSur, BorderLayout.SOUTH);

        // Eventos
        btnAddIngrediente.addActionListener(e -> {
            String insumoSeleccionado = AutoCompletarCombo.seleccion(comboIngredientes);   // [NUEVO] solo ingredientes válidos
            if (insumoSeleccionado == null) { JOptionPane.showMessageDialog(this, "Elige un ingrediente de la lista (escribe para buscar y selecciónalo)."); return; }
            String cantidad = txtCantidadReq.getText().trim();
            if(!cantidad.isEmpty()) {
                int separador = insumoSeleccionado.indexOf(" - ");
                String idSeleccionado = insumoSeleccionado.substring(0, separador).trim();
                String nombreSeleccionado = insumoSeleccionado.substring(separador + 3).trim();
                // [NUEVO] Validaciones: cantidad numérica mayor que cero e ingrediente no repetido
                try {
                    if (new BigDecimal(cantidad.replace(",", ".")).signum() <= 0) throw new NumberFormatException();
                } catch (NumberFormatException nfe) {
                    JOptionPane.showMessageDialog(this, "La cantidad requerida debe ser un número mayor que cero.",
                            "Cantidad inválida", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                for (int fila = 0; fila < modeloTablaIngredientes.getRowCount(); fila++) {
                    if (idSeleccionado.equals(String.valueOf(modeloTablaIngredientes.getValueAt(fila, 0)))) {
                        JOptionPane.showMessageDialog(this,
                                "Ese ingrediente ya está en la receta. Quítalo primero si quieres cambiar su cantidad.",
                                "Ingrediente repetido", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                }
                modeloTablaIngredientes.addRow(new Object[]{idSeleccionado, nombreSeleccionado, cantidad});
                txtCantidadReq.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Ingrese la cantidad requerida.", "Advertencia", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnQuitarIngrediente.addActionListener(e -> {
            int filaSeleccionada = tablaIngredientes.getSelectedRow();
            if (filaSeleccionada >= 0) {
                modeloTablaIngredientes.removeRow(tablaIngredientes.convertRowIndexToModel(filaSeleccionada));
            } else {
                JOptionPane.showMessageDialog(this, "Seleccione un ingrediente de la tabla para quitarlo.", "Sin selección", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnLimpiarReceta.addActionListener(e -> {
            if (modoEdicion) {
                this.onCancelarEdicion.run();
                return;
            }
            txtNombreReceta.setText("");
            txtCantidadReq.setText("");
            txtPorciones.setText("");
            txtPasos.setText("");
            modeloTablaIngredientes.setRowCount(0); // Vaciar tabla
            limpiarImagen();   // [NUEVO]
        });

        btnGuardarReceta.addActionListener(e -> {
            DatosReceta receta = obtenerDatosReceta();
            if (receta == null) return;
            if (!modoEdicion) {
                try {
                    Map<Integer, BigDecimal> detalle = new LinkedHashMap<>();
                    for (Object[] fila : receta.detalleIngredientes) detalle.put(Integer.parseInt(String.valueOf(fila[0])), new BigDecimal(String.valueOf(fila[2]).replace(",", ".")));
                    new InventarioDAO().guardarReceta(receta.nombre, Integer.parseInt(receta.porciones.replace(" porciones", "")), receta.pasos, detalle);
                    // [NUEVO] Asocia la imagen elegida (si hay) a la receta recién guardada
                    try { new RecetaImagenDAO().asignar(receta.nombre, rutaImagen); }
                    catch (SQLException exImg) {
                        JOptionPane.showMessageDialog(this, "La receta se guardó, pero no se pudo asociar la imagen: " + exImg.getMessage());
                    }
                    JOptionPane.showMessageDialog(this, "Receta guardada correctamente en MySQL.");
                    txtNombreReceta.setText(""); txtPorciones.setText("3"); txtPasos.setText(""); modeloTablaIngredientes.setRowCount(0);
                    limpiarImagen();   // [NUEVO]
                } catch (Exception ex) { JOptionPane.showMessageDialog(this, "No se pudo guardar la receta: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
                return;
            }
            if (this.onGuardarEdicion != null) this.onGuardarEdicion.accept(receta);
        });

        add(card, BorderLayout.CENTER);
    }

    /** [NUEVO] Vuelve a leer los ingredientes de MySQL (para ver los registrados después de abrir la app). */
    public void recargarIngredientes() {
        if (comboIngredientes == null) return;
        try {
            List<String> items = new ArrayList<>();
            for (InventarioDAO.Ingrediente ing : new InventarioDAO().ingredientes())
                items.add(ing.id + " - " + ing.nombre + " (" + ing.unidad + ")");
            AutoCompletarCombo.establecerItems(comboIngredientes, items);
        } catch (SQLException ex) {
            // Se conserva la lista actual si no se puede consultar.
        }
    }

    private void limpiarImagen() {   // [NUEVO]
        rutaImagen = null;
        if (txtImagen != null) txtImagen.setText(SIN_IMAGEN);
    }

    static PanelReceta crearFormularioEdicion(String nombre, String ingredientes, String porciones, Object detalleGuardado, String pasos, String imagen,
                                               Consumer<DatosReceta> onGuardar, Runnable onCancelar) {
        PanelReceta formulario = new PanelReceta(true, onGuardar, onCancelar);
        formulario.txtNombreReceta.setText(nombre);
        formulario.txtPorciones.setText(porciones.replaceFirst("\\s+porciones?$", "").trim());
        formulario.txtPasos.setText(pasos);
        formulario.rutaImagen = imagen;
        formulario.txtImagen.setText(imagen == null || imagen.isBlank() ? SIN_IMAGEN : imagen);
        formulario.modeloTablaIngredientes.setRowCount(0);

        if (detalleGuardado instanceof List<?>) {
            for (Object filaGuardada : (List<?>) detalleGuardado) {
                if (filaGuardada instanceof Object[]) {
                    formulario.modeloTablaIngredientes.addRow(((Object[]) filaGuardada).clone());
                }
            }
        }
        if (formulario.modeloTablaIngredientes.getRowCount() == 0) {
            for (String ingrediente : ingredientes.split(",")) {
                String nombreIngrediente = ingrediente.trim();
                if (!nombreIngrediente.isEmpty()) {
                    formulario.modeloTablaIngredientes.addRow(new Object[]{idIngrediente(nombreIngrediente), nombreIngrediente, ""});
                }
            }
        }
        return formulario;
    }

    private DatosReceta obtenerDatosReceta() {
        if (tablaIngredientes.isEditing() && !tablaIngredientes.getCellEditor().stopCellEditing()) return null;

        String nombreNuevo = txtNombreReceta.getText().trim();
        String porcionesNuevas = txtPorciones.getText().trim();
        try {
            int cantidadPorciones = Integer.parseInt(porcionesNuevas);
            if (nombreNuevo.isEmpty() || PLACEHOLDER_NOMBRE.equals(nombreNuevo) || cantidadPorciones < 1 || modeloTablaIngredientes.getRowCount() == 0) {
                throw new IllegalArgumentException();
            }

            StringBuilder listaIngredientes = new StringBuilder();
            List<Object[]> detalleIngredientes = new ArrayList<>();
            for (int fila = 0; fila < modeloTablaIngredientes.getRowCount(); fila++) {
                if (listaIngredientes.length() > 0) listaIngredientes.append(", ");
                listaIngredientes.append(modeloTablaIngredientes.getValueAt(fila, 1));
                detalleIngredientes.add(new Object[]{
                    modeloTablaIngredientes.getValueAt(fila, 0),
                    modeloTablaIngredientes.getValueAt(fila, 1),
                    modeloTablaIngredientes.getValueAt(fila, 2)
                });
            }
            return new DatosReceta(nombreNuevo, listaIngredientes.toString(), cantidadPorciones + " porciones", detalleIngredientes, txtPasos.getText(), rutaImagen);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Ingrese un nombre, al menos un ingrediente y una cantidad de porciones válida.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private static String idIngrediente(String nombre) {
        String ingrediente = nombre.toLowerCase();
        if (ingrediente.contains("leche")) return "1";
        if (ingrediente.contains("huevo")) return "2";
        if (ingrediente.contains("harina")) return "3";
        if (ingrediente.contains("mantequilla")) return "4";
        return "";
    }

    static class DatosReceta {
        final String nombre;
        final String ingredientes;
        final String porciones;
        final List<Object[]> detalleIngredientes;
        final String pasos;
        final String imagen;

        DatosReceta(String nombre, String ingredientes, String porciones, List<Object[]> detalleIngredientes, String pasos, String imagen) {
            this.nombre = nombre;
            this.ingredientes = ingredientes;
            this.porciones = porciones;
            this.detalleIngredientes = detalleIngredientes;
            this.pasos = pasos;
            this.imagen = imagen;
        }
    }
}
package com.cocinaCasera.ui;

import javax.swing.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Autocompletado para un JComboBox de texto (RF-01): al escribir se filtra la lista ignorando
 * mayúsculas y acentos. La selección siempre se restringe a elementos que existen en la lista
 * (en el sistema, ingredientes con ID válido de la base de datos).
 */
public final class AutoCompletarCombo {

    private static final String CLAVE = "autocompletar.todos";

    private AutoCompletarCombo() { }

    /** Activa el autocompletado sobre el combo con los elementos que tenga en este momento. */
    public static void instalar(JComboBox<String> combo) {
        List<String> todos = new ArrayList<>();
        for (int i = 0; i < combo.getItemCount(); i++) todos.add(combo.getItemAt(i));
        combo.putClientProperty(CLAVE, todos);
        combo.setEditable(true);
        JTextField editor = editor(combo);
        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP: case KeyEvent.VK_DOWN: case KeyEvent.VK_LEFT: case KeyEvent.VK_RIGHT:
                    case KeyEvent.VK_ENTER: case KeyEvent.VK_ESCAPE: case KeyEvent.VK_TAB: case KeyEvent.VK_SHIFT:
                        return;
                    default:
                        filtrar(combo, editor.getText());
                }
            }
        });
    }

    /** Reemplaza los elementos disponibles (por ejemplo, al registrar un ingrediente nuevo). */
    public static void establecerItems(JComboBox<String> combo, List<String> items) {
        String previo = combo.isEditable() ? editor(combo).getText().trim() : (String) combo.getSelectedItem();
        combo.putClientProperty(CLAVE, new ArrayList<>(items));
        combo.setModel(new DefaultComboBoxModel<>(items.toArray(new String[0])));
        if (previo != null && items.contains(previo)) combo.setSelectedItem(previo);
        else if (!items.isEmpty()) combo.setSelectedIndex(0);
    }

    /**
     * Elemento válido que corresponde a lo escrito: coincidencia exacta, o la única coincidencia
     * parcial. Devuelve null si no hay coincidencia o es ambigua.
     */
    public static String seleccion(JComboBox<String> combo) {
        String texto = combo.isEditable() ? editor(combo).getText().trim()
                                          : String.valueOf(combo.getSelectedItem());
        if (texto.isEmpty()) return null;
        List<String> todos = todos(combo);
        for (String s : todos) if (s.equalsIgnoreCase(texto)) return s;
        List<String> parciales = coincidencias(todos, texto);
        return parciales.size() == 1 ? parciales.get(0) : null;
    }

    // ------------------------------------------------------------ interno

    static void filtrar(JComboBox<String> combo, String texto) {
        JTextField editor = editor(combo);
        int caret = editor.getCaretPosition();
        DefaultComboBoxModel<String> modelo = new DefaultComboBoxModel<>();
        for (String s : coincidencias(todos(combo), texto)) modelo.addElement(s);
        modelo.setSelectedItem(null);
        combo.setModel(modelo);
        editor.setText(texto);
        editor.setCaretPosition(Math.min(caret, texto.length()));
        if (combo.isShowing()) {
            if (modelo.getSize() > 0) combo.showPopup(); else combo.hidePopup();
        }
    }

    static List<String> coincidencias(List<String> todos, String texto) {
        String filtro = normalizar(texto);
        List<String> out = new ArrayList<>();
        for (String s : todos) if (normalizar(s).contains(filtro)) out.add(s);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<String> todos(JComboBox<String> combo) {
        Object o = combo.getClientProperty(CLAVE);
        return o instanceof List ? (List<String>) o : new ArrayList<>();
    }

    private static JTextField editor(JComboBox<String> combo) {
        return (JTextField) combo.getEditor().getEditorComponent();
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
    }
}

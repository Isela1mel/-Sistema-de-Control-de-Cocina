package com.cocinaCasera.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import com.cocinaCasera.dao.CatalogoDAO;   // [NUEVO]
import com.cocinaCasera.dao.UsuarioDAO;    // [NUEVO]
import java.sql.SQLException;              // [NUEVO]

/**
 * Pantalla de inicio de sesión con botón de alto contraste y diseño centrado.
 */
public class PanelLogin extends JPanel {

    private JTextField txtUsuario;
    private JPasswordField txtPassword;

    public PanelLogin(ActionListener onLoginSuccess) {
        setLayout(new GridBagLayout());
        setBackground(new Color(15, 23, 42)); // Fondo oscuro (#0f172a)

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
            BorderFactory.createEmptyBorder(30, 30, 30, 30)
        ));
        card.setPreferredSize(new Dimension(380, 375));

        JLabel lblTitulo = new JLabel("Acceso al Sistema");
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitulo.setForeground(new Color(15, 23, 42));
        lblTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblUser = new JLabel("Usuario (Admin Hogar):");
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblUser.setForeground(new Color(71, 85, 105));
        lblUser.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtUsuario = new JTextField("ADMIN_admin");
        txtUsuario.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtUsuario.setMaximumSize(new Dimension(320, 35));

        JLabel lblPass = new JLabel("Contraseña local:");
        lblPass.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPass.setForeground(new Color(71, 85, 105));
        lblPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtPassword = new JPasswordField("12345");
        txtPassword.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtPassword.setMaximumSize(new Dimension(320, 35));

        // Botón con color fuerte y alto contraste para que se vea claramente
        JButton btnAcceder = new JButton("Acceder al Sistema");
        btnAcceder.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnAcceder.setBackground(new Color(15, 23, 42)); // Oscuro (#0f172a)
        btnAcceder.setFocusPainted(false);
        btnAcceder.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnAcceder.setMaximumSize(new Dimension(320, 45));
        btnAcceder.setAlignmentX(Component.CENTER_ALIGNMENT);

        // [NUEVO] Acceso validado contra la tabla usuario (predeterminado: ADMIN_admin / 12345).
        btnAcceder.addActionListener(e -> {
            if (txtUsuario.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ingrese un usuario válido.", "Error", JOptionPane.ERROR_MESSAGE);
            } else if (validarAcceso()) {
                onLoginSuccess.actionPerformed(e);
            }
        });
        txtUsuario.addActionListener(e -> btnAcceder.doClick());
        txtPassword.addActionListener(e -> btnAcceder.doClick());

        JButton btnNuevoUsuario = new JButton("Crear usuario nuevo");
        btnNuevoUsuario.setBorderPainted(false);
        btnNuevoUsuario.setContentAreaFilled(false);
        btnNuevoUsuario.setFocusPainted(false);
        btnNuevoUsuario.setForeground(new Color(37, 99, 235));
        btnNuevoUsuario.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNuevoUsuario.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnNuevoUsuario.addActionListener(e -> crearUsuarioNuevo());

        card.add(lblTitulo);
        card.add(Box.createRigidArea(new Dimension(0, 20)));
        card.add(lblUser);
        card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(txtUsuario);
        card.add(Box.createRigidArea(new Dimension(0, 15)));
        card.add(lblPass);
        card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(txtPassword);
        card.add(Box.createRigidArea(new Dimension(0, 25)));
        card.add(btnAcceder);
        card.add(Box.createRigidArea(new Dimension(0, 8)));   // [NUEVO]
        card.add(btnNuevoUsuario);                             // [NUEVO]

        add(card);
    }

    /** [NUEVO] Valida usuario y contraseña en MySQL; deja listos el usuario predeterminado y el catálogo base. */
    private boolean validarAcceso() {
        char[] clave = txtPassword.getPassword();
        try {
            UsuarioDAO dao = new UsuarioDAO();
            dao.asegurarUsuarioPredeterminado();
            if (dao.autenticar(txtUsuario.getText().trim(), clave) == null) {
                JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.",
                        "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo validar el acceso en la base de datos:\n" + ex.getMessage(),
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
            return false;
        } finally {
            java.util.Arrays.fill(clave, '\0');
        }
        // Catálogo base de ingredientes (idempotente): si falla, no impide entrar.
        try { new CatalogoDAO().cargarCatalogoBase(); } catch (SQLException ignorado) { }
        return true;
    }

    /** [NUEVO] Alta opcional de otro usuario de acceso. */
    private void crearUsuarioNuevo() {
        JTextField usuario = new JTextField(15);
        JTextField nombre = new JTextField(15);
        JPasswordField clave = new JPasswordField(15);
        JPasswordField repetir = new JPasswordField(15);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Usuario:")); form.add(usuario);
        form.add(new JLabel("Nombre completo:")); form.add(nombre);
        form.add(new JLabel("Contraseña:")); form.add(clave);
        form.add(new JLabel("Repetir contraseña:")); form.add(repetir);
        if (JOptionPane.showConfirmDialog(this, form, "Crear usuario nuevo",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String c1 = new String(clave.getPassword());
        if (!c1.equals(new String(repetir.getPassword()))) {
            JOptionPane.showMessageDialog(this, "Las contraseñas no coinciden.", "Datos inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            UsuarioDAO dao = new UsuarioDAO();
            dao.asegurarUsuarioPredeterminado();   // el usuario predeterminado siempre queda disponible
            dao.crear(usuario.getText(), c1, nombre.getText());
            JOptionPane.showMessageDialog(this, "Usuario creado. Ya puedes iniciar sesión con él.");
            txtUsuario.setText(usuario.getText().trim());
            txtPassword.setText("");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos inválidos", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            String msg = ex.getErrorCode() == 1062 ? "Ya existe un usuario con ese nombre." : ex.getMessage();
            JOptionPane.showMessageDialog(this, "No se pudo crear el usuario:\n" + msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
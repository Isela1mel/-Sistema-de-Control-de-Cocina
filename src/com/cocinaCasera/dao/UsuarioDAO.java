package com.cocinaCasera.dao;

import com.cocinaCasera.config.ConexionBD;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;

/**
 * Acceso a la tabla usuario (credenciales locales).
 * Las contraseñas nunca se guardan en texto plano: se almacenan con PBKDF2-HMAC-SHA256
 * en el formato  pbkdf2$iteraciones$sal$hash  (cabe en password_hash VARCHAR(255)).
 */
public class UsuarioDAO {

    /** Usuario que trae el sistema desde el inicio (el mismo que ya aparecía en el login). */
    public static final String USUARIO_PREDETERMINADO = "ADMIN_admin";
    public static final String PASSWORD_PREDETERMINADA = "12345";
    private static final String NOMBRE_PREDETERMINADO = "Administrador del Hogar";

    private static final int ITERACIONES = 120_000;
    private static final int BYTES_SAL = 16;
    private static final int BITS_HASH = 256;

    public static class UsuarioSesion {
        public final int id;
        public final String nombreUsuario;
        public final String nombreCompleto;

        public UsuarioSesion(int id, String nombreUsuario, String nombreCompleto) {
            this.id = id;
            this.nombreUsuario = nombreUsuario;
            this.nombreCompleto = nombreCompleto;
        }
    }

    /** Si la tabla usuario está vacía, registra el usuario predeterminado. No modifica usuarios existentes. */
    public void asegurarUsuarioPredeterminado() throws SQLException {
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) FROM usuario");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            if (rs.getLong(1) > 0) return;
        }
        crear(USUARIO_PREDETERMINADO, PASSWORD_PREDETERMINADA, NOMBRE_PREDETERMINADO);
    }

    /** Devuelve los datos del usuario si las credenciales son correctas; null si no lo son. */
    public UsuarioSesion autenticar(String usuario, char[] password) throws SQLException {
        String sql = "SELECT id_usuario, nombre_usuario, password_hash, nombre_completo "
                   + "FROM usuario WHERE nombre_usuario=? AND activo=1";
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                if (!verificar(password, rs.getString("password_hash"))) return null;
                return new UsuarioSesion(rs.getInt("id_usuario"), rs.getString("nombre_usuario"),
                        rs.getString("nombre_completo"));
            }
        }
    }

    /** Registra un usuario nuevo. Lanza IllegalArgumentException si los datos no son válidos. */
    public void crear(String usuario, String password, String nombreCompleto) throws SQLException {
        String u = usuario == null ? "" : usuario.trim();
        if (u.length() < 3 || u.length() > 50 || u.contains(" "))
            throw new IllegalArgumentException("El usuario debe tener de 3 a 50 caracteres y no llevar espacios.");
        if (password == null || password.length() < 4)
            throw new IllegalArgumentException("La contraseña debe tener al menos 4 caracteres.");
        String sql = "INSERT INTO usuario(nombre_usuario, password_hash, nombre_completo) VALUES(?,?,?)";
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u);
            ps.setString(2, generarHash(password.toCharArray()));
            if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) ps.setNull(3, java.sql.Types.VARCHAR);
            else ps.setString(3, nombreCompleto.trim());
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ hash

    static String generarHash(char[] password) {
        byte[] sal = new byte[BYTES_SAL];
        new SecureRandom().nextBytes(sal);
        byte[] hash = pbkdf2(password, sal, ITERACIONES);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERACIONES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    static boolean verificar(char[] password, String almacenado) {
        if (almacenado == null) return false;
        String[] partes = almacenado.split("\\$");
        if (partes.length != 4 || !"pbkdf2".equals(partes[0])) return false;
        try {
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = pbkdf2(password, sal, iteraciones);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] sal, int iteraciones) {
        try {
            SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return f.generateSecret(new PBEKeySpec(password, sal, iteraciones, BITS_HASH)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña.", e);
        }
    }
}

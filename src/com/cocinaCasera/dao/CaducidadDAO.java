package com.cocinaCasera.dao;

import com.cocinaCasera.config.ConexionBD;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Control de fechas de caducidad: alertas de lotes por vencer, lotes ya vencidos
 * y registro de la merma correspondiente (RF-03 / requerimiento 6).
 */
public class CaducidadDAO {

    public static class LoteAlerta {
        public final long idLote;
        public final int idIngrediente;
        public final String ingrediente;
        public final BigDecimal cantidad;
        public final String unidad;
        public final LocalDate fechaCaducidad;
        public final long diasRestantes; // negativo = ya venció

        public LoteAlerta(long idLote, int idIngrediente, String ingrediente, BigDecimal cantidad,
                          String unidad, LocalDate fechaCaducidad, long diasRestantes) {
            this.idLote = idLote;
            this.idIngrediente = idIngrediente;
            this.ingrediente = ingrediente;
            this.cantidad = cantidad;
            this.unidad = unidad;
            this.fechaCaducidad = fechaCaducidad;
            this.diasRestantes = diasRestantes;
        }

        public boolean vencido() { return diasRestantes < 0; }
    }

    private static final String SELECT_BASE =
        "SELECT l.id_lote, i.id_ingrediente, i.nombre, l.cantidad_actual, u.abreviatura, "
      + "l.fecha_caducidad, DATEDIFF(l.fecha_caducidad, CURRENT_DATE()) AS dias "
      + "FROM inventario_lote l "
      + "JOIN ingrediente i ON i.id_ingrediente = l.id_ingrediente "
      + "JOIN unidad_medida u ON u.id_unidad = i.id_unidad "
      + "WHERE l.cantidad_actual > 0 AND l.fecha_caducidad IS NOT NULL ";

    /** Lotes con existencia que ya vencieron más los que vencen dentro de los próximos {@code dias} días. */
    public List<LoteAlerta> alertas(int dias) throws SQLException {
        String sql = SELECT_BASE + "AND l.fecha_caducidad <= DATE_ADD(CURRENT_DATE(), INTERVAL ? DAY) "
                   + "ORDER BY l.fecha_caducidad, i.nombre";
        List<LoteAlerta> out = new ArrayList<>();
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new LoteAlerta(rs.getLong(1), rs.getInt(2), rs.getString(3), rs.getBigDecimal(4),
                            rs.getString(5), rs.getDate(6).toLocalDate(), rs.getLong(7)));
                }
            }
        }
        return out;
    }

    /** Cuenta {vencidos, porCaducar} dentro de los próximos {@code dias} días. */
    public int[] contar(int dias) throws SQLException {
        int vencidos = 0, proximos = 0;
        for (LoteAlerta a : alertas(dias)) {
            if (a.vencido()) vencidos++; else proximos++;
        }
        return new int[]{vencidos, proximos};
    }

    /**
     * Registra como MERMA todos los lotes vencidos que aún tienen existencia y deja su cantidad en 0.
     * Todo ocurre en una sola transacción: o se registran todos o ninguno. Devuelve cuántos lotes se procesaron.
     */
    public int registrarMermaVencidos() throws SQLException {
        String consulta =
            "SELECT l.id_lote, l.cantidad_actual, i.nombre, l.fecha_caducidad "
          + "FROM inventario_lote l JOIN ingrediente i ON i.id_ingrediente = l.id_ingrediente "
          + "WHERE l.cantidad_actual > 0 AND l.fecha_caducidad < CURRENT_DATE() "
          + "ORDER BY l.id_lote FOR UPDATE";
        try (Connection cn = ConexionBD.conectar()) {
            cn.setAutoCommit(false);
            try {
                List<Object[]> lotes = new ArrayList<>();
                try (PreparedStatement ps = cn.prepareStatement(consulta);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lotes.add(new Object[]{rs.getLong(1), rs.getBigDecimal(2), rs.getString(3), rs.getDate(4)});
                    }
                }
                for (Object[] lote : lotes) {
                    long idLote = (Long) lote[0];
                    BigDecimal cantidad = (BigDecimal) lote[1];
                    String descripcion = "Merma por caducidad: " + lote[2] + " (lote " + idLote
                                       + ", venció " + lote[3] + ")";
                    long idTransaccion;
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO transaccion(tipo, descripcion) VALUES('MERMA', ?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, descripcion);
                        ps.executeUpdate();
                        try (ResultSet k = ps.getGeneratedKeys()) { k.next(); idTransaccion = k.getLong(1); }
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO detalle_transaccion(id_transaccion, id_lote, cantidad) VALUES(?,?,?)")) {
                        ps.setLong(1, idTransaccion);
                        ps.setLong(2, idLote);
                        ps.setBigDecimal(3, cantidad);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "UPDATE inventario_lote SET cantidad_actual = 0 WHERE id_lote = ?")) {
                        ps.setLong(1, idLote);
                        ps.executeUpdate();
                    }
                }
                cn.commit();
                return lotes.size();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Días de vida útil predeterminados del ingrediente, o null si no tiene. */
    public Integer diasVidaUtil(int idIngrediente) throws SQLException {
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT dias_vida_util FROM ingrediente WHERE id_ingrediente = ?")) {
            ps.setInt(1, idIngrediente);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                int dias = rs.getInt(1);
                return rs.wasNull() ? null : dias;
            }
        }
    }
}

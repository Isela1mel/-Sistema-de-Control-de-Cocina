package com.cocinaCasera.dao;

import com.cocinaCasera.config.ConexionBD;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reportes de suministro (requerimiento 4) y cálculo de adquisiciones (requerimiento 7).
 *
 * Fórmula del PDF (insumo limitante):
 *     R_posibles = MIN( piso( Stock_Disponible[i] / Cantidad_Requerida[i] ) )
 * El stock disponible solo cuenta lotes con existencia y no vencidos.
 */
public class SuministroDAO {

    /** Una fila receta-ingrediente con su stock vigente y para cuántas preparaciones alcanza. */
    public static class Linea {
        public final int idReceta;
        public final String receta;
        public final int porcionesBase;
        public final int idIngrediente;
        public final String ingrediente;
        public final String unidad;
        public final BigDecimal requerida;     // por preparación (porciones_base porciones)
        public final BigDecimal disponible;    // stock vigente
        public final Long preparaciones;       // null = sin límite (requerida <= 0)

        Linea(int idReceta, String receta, int porcionesBase, int idIngrediente, String ingrediente,
              String unidad, BigDecimal requerida, BigDecimal disponible) {
            this.idReceta = idReceta;
            this.receta = receta;
            this.porcionesBase = porcionesBase;
            this.idIngrediente = idIngrediente;
            this.ingrediente = ingrediente;
            this.unidad = unidad;
            this.requerida = requerida;
            this.disponible = disponible;
            this.preparaciones = requerida.signum() <= 0
                    ? null
                    : disponible.divide(requerida, 0, RoundingMode.FLOOR).longValue();
        }
    }

    public static class ResumenReceta {
        public final int idReceta;
        public final String nombre;
        public final int porcionesBase;
        public long preparaciones;
        public String limitante;
        public final List<Linea> lineas = new ArrayList<>();

        ResumenReceta(int idReceta, String nombre, int porcionesBase) {
            this.idReceta = idReceta;
            this.nombre = nombre;
            this.porcionesBase = porcionesBase;
        }

        public long porciones() { return preparaciones * porcionesBase; }
    }

    public static class Reporte {
        public final List<ResumenReceta> recetas = new ArrayList<>();
        public long minimo, maximo;
        public double mediana;
        public int recetasDisponibles; // recetas que se pueden preparar al menos una vez
    }

    public static class LineaCompra {
        public final int idIngrediente;
        public final String ingrediente;
        public final String unidad;
        public final BigDecimal necesario;
        public final BigDecimal disponible;
        public final BigDecimal faltante;

        LineaCompra(int idIngrediente, String ingrediente, String unidad, BigDecimal necesario, BigDecimal disponible) {
            this.idIngrediente = idIngrediente;
            this.ingrediente = ingrediente;
            this.unidad = unidad;
            this.necesario = necesario;
            this.disponible = disponible;
            this.faltante = necesario.subtract(disponible).max(BigDecimal.ZERO);
        }
    }

    // ------------------------------------------------------------ reporte

    public Reporte reporteSuministro() throws SQLException {
        Reporte reporte = new Reporte();
        Map<Integer, ResumenReceta> porId = new LinkedHashMap<>();
        try (Connection cn = ConexionBD.conectar()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT id_receta, nombre, porciones_base FROM receta WHERE activa = 1 ORDER BY nombre");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ResumenReceta r = new ResumenReceta(rs.getInt(1), rs.getString(2), rs.getInt(3));
                    porId.put(r.idReceta, r);
                    reporte.recetas.add(r);
                }
            }
            for (Linea l : lineas(cn)) {
                ResumenReceta r = porId.get(l.idReceta);
                if (r != null) r.lineas.add(l);
            }
        }

        List<Long> valores = new ArrayList<>();
        for (ResumenReceta r : reporte.recetas) {
            Long minimo = null;
            String limitante = null;
            for (Linea l : r.lineas) {
                if (l.preparaciones == null) continue;
                if (minimo == null || l.preparaciones < minimo) {
                    minimo = l.preparaciones;
                    limitante = l.ingrediente;
                }
            }
            r.preparaciones = minimo == null ? 0 : minimo;
            r.limitante = r.lineas.isEmpty() ? "Sin ingredientes asociados" : limitante;
            valores.add(r.preparaciones);
            if (r.preparaciones >= 1) reporte.recetasDisponibles++;
        }
        if (!valores.isEmpty()) {
            Collections.sort(valores);
            reporte.minimo = valores.get(0);
            reporte.maximo = valores.get(valores.size() - 1);
            int n = valores.size();
            reporte.mediana = n % 2 == 1
                    ? valores.get(n / 2)
                    : (valores.get(n / 2 - 1) + valores.get(n / 2)) / 2.0;
        }
        return reporte;
    }

    // ------------------------------------------------------------ compras

    /**
     * Calcula qué hay que comprar para preparar las porciones indicadas de cada receta.
     * @param porcionesPorReceta id_receta -> porciones a preparar (las de 0 o menos se ignoran)
     * Las cantidades se escalan igual que el consumo de recetas: cantidad * porciones / porciones_base.
     * Si varias recetas usan el mismo ingrediente, se suma lo necesario antes de compararlo con el stock.
     */
    public List<LineaCompra> calcularCompras(Map<Integer, Integer> porcionesPorReceta) throws SQLException {
        Map<Integer, BigDecimal> necesario = new LinkedHashMap<>();
        Map<Integer, Linea> referencia = new LinkedHashMap<>();
        try (Connection cn = ConexionBD.conectar()) {
            for (Linea l : lineas(cn)) {
                Integer porciones = porcionesPorReceta.get(l.idReceta);
                if (porciones == null || porciones <= 0) continue;
                BigDecimal requerido = l.requerida.multiply(BigDecimal.valueOf(porciones))
                        .divide(BigDecimal.valueOf(l.porcionesBase), 3, RoundingMode.HALF_UP);
                necesario.merge(l.idIngrediente, requerido, BigDecimal::add);
                referencia.putIfAbsent(l.idIngrediente, l);
            }
        }
        List<LineaCompra> out = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> e : necesario.entrySet()) {
            Linea ref = referencia.get(e.getKey());
            out.add(new LineaCompra(ref.idIngrediente, ref.ingrediente, ref.unidad, e.getValue(), ref.disponible));
        }
        out.sort((a, b) -> a.ingrediente.compareToIgnoreCase(b.ingrediente));
        return out;
    }

    // ------------------------------------------------------------ interno

    private List<Linea> lineas(Connection cn) throws SQLException {
        String sql =
            "SELECT r.id_receta, r.nombre, r.porciones_base, i.id_ingrediente, i.nombre, u.abreviatura, "
          + "ri.cantidad_requerida, "
          + "COALESCE((SELECT SUM(l.cantidad_actual) FROM inventario_lote l "
          + "          WHERE l.id_ingrediente = i.id_ingrediente AND l.cantidad_actual > 0 "
          + "            AND (l.fecha_caducidad IS NULL OR l.fecha_caducidad >= CURRENT_DATE())), 0) AS disponible "
          + "FROM receta r "
          + "JOIN receta_ingrediente ri ON ri.id_receta = r.id_receta "
          + "JOIN ingrediente i ON i.id_ingrediente = ri.id_ingrediente "
          + "JOIN unidad_medida u ON u.id_unidad = i.id_unidad "
          + "WHERE r.activa = 1 ORDER BY r.nombre, i.nombre";
        List<Linea> out = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Linea(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getString(5),
                        rs.getString(6), rs.getBigDecimal(7), rs.getBigDecimal(8)));
            }
        }
        return out;
    }
}

package com.cocinaCasera.dao;

import com.cocinaCasera.config.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Catálogo base de ingredientes comunes que provee el sistema (origen = 'CATALOGO').
 * La carga es idempotente: solo agrega los que todavía no existen (el nombre es único),
 * así que se puede ejecutar cuantas veces sea necesario sin duplicar ni consumir IDs.
 * Solo inserta datos; no altera la estructura de la base.
 */
public class CatalogoDAO {

    // nombre, unidad (abreviatura de unidad_medida), días de vida útil, nota
    private static final Object[][] CATALOGO = {
        // Lácteos y huevo
        {"Huevo", "pz", 21, "Refrigerar"},
        {"Mantequilla", "g", 60, "Refrigerar"},
        {"Queso fresco", "g", 10, "Refrigerar"},
        {"Queso Oaxaca", "g", 21, "Refrigerar"},
        {"Crema", "ml", 14, "Refrigerar"},
        {"Yogur natural", "g", 14, "Refrigerar"},
        // Granos, harinas y panes
        {"Harina de trigo", "g", 365, "Lugar seco"},
        {"Arroz", "g", 720, "Lugar seco"},
        {"Frijol", "g", 720, "Lugar seco"},
        {"Pasta", "g", 720, "Lugar seco"},
        {"Avena", "g", 365, "Lugar seco"},
        {"Tortilla de maíz", "pz", 5, null},
        {"Pan de caja", "pz", 7, null},
        // Carnes y pescado
        {"Pollo", "g", 2, "Refrigerar o congelar"},
        {"Carne molida de res", "g", 2, "Refrigerar o congelar"},
        {"Bistec de res", "g", 3, "Refrigerar o congelar"},
        {"Carne de cerdo", "g", 3, "Refrigerar o congelar"},
        {"Pescado", "g", 2, "Refrigerar o congelar"},
        {"Jamón", "g", 7, "Refrigerar"},
        {"Tocino", "g", 14, "Refrigerar"},
        // Verduras y frutas
        {"Jitomate", "g", 7, null},
        {"Cebolla", "g", 30, null},
        {"Ajo", "g", 60, null},
        {"Papa", "g", 30, null},
        {"Zanahoria", "g", 21, null},
        {"Calabacita", "g", 7, null},
        {"Chile jalapeño", "g", 14, null},
        {"Cilantro", "g", 7, "Refrigerar"},
        {"Lechuga", "pz", 7, "Refrigerar"},
        {"Aguacate", "pz", 5, null},
        {"Limón", "pz", 14, null},
        {"Plátano", "pz", 5, null},
        {"Manzana", "pz", 21, null},
        // Despensa
        {"Azúcar", "g", 730, "Lugar seco"},
        {"Sal", "g", 1825, "Lugar seco"},
        {"Aceite vegetal", "ml", 365, null},
        {"Vinagre", "ml", 730, null},
        {"Polvo para hornear", "g", 365, "Lugar seco"},
        {"Vainilla", "ml", 730, null},
        {"Canela molida", "g", 730, "Lugar seco"},
        {"Pimienta negra", "g", 730, "Lugar seco"},
        {"Miel", "g", 730, null},
        {"Mayonesa", "g", 90, "Refrigerar tras abrir"},
    };

    /** Inserta los ingredientes del catálogo que falten. Devuelve cuántos se agregaron. */
    public int cargarCatalogoBase() throws SQLException {
        String sql = "INSERT INTO ingrediente (nombre, id_unidad, dias_vida_util, origen, notas) "
                   + "SELECT ?, u.id_unidad, ?, 'CATALOGO', ? FROM unidad_medida u "
                   + "WHERE u.abreviatura = ? AND NOT EXISTS (SELECT 1 FROM ingrediente WHERE nombre = ?)";
        int agregados = 0;
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            for (Object[] fila : CATALOGO) {
                ps.setString(1, (String) fila[0]);
                ps.setInt(2, (Integer) fila[2]);
                if (fila[3] == null) ps.setNull(3, java.sql.Types.VARCHAR); else ps.setString(3, (String) fila[3]);
                ps.setString(4, (String) fila[1]);
                ps.setString(5, (String) fila[0]);
                agregados += ps.executeUpdate();
            }
        }
        return agregados;
    }
}

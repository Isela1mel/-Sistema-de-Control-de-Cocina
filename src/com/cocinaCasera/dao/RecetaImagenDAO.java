package com.cocinaCasera.dao;

import com.cocinaCasera.config.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Guarda la ruta de la imagen de una receta (columna receta.imagen_url). */
public class RecetaImagenDAO {

    /** Asigna la imagen a la receta con ese nombre (el nombre de receta es único). */
    public void asignar(String nombreReceta, String ruta) throws SQLException {
        if (ruta == null || ruta.trim().isEmpty()) return;
        try (Connection cn = ConexionBD.conectar();
             PreparedStatement ps = cn.prepareStatement("UPDATE receta SET imagen_url = ? WHERE nombre = ?")) {
            ps.setString(1, ruta.trim());
            ps.setString(2, nombreReceta.trim());
            ps.executeUpdate();
        }
    }
}

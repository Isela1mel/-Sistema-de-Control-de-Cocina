package com.cocinaCasera.ui;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Permite elegir la imagen de una receta. La copia a la carpeta "imagenes_recetas" (junto al proyecto)
 * y devuelve la ruta relativa, que es la que se guarda en receta.imagen_url y la que lee el catálogo.
 */
public final class SelectorImagenReceta {

    static final String CARPETA = "imagenes_recetas";

    private SelectorImagenReceta() { }

    /** Devuelve la ruta a guardar en la base, o null si el usuario canceló. */
    public static String elegir(Component padre) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Elegir imagen de la receta");
        chooser.setFileFilter(new FileNameExtensionFilter("Imágenes (png, jpg, jpeg, gif)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(padre) != JFileChooser.APPROVE_OPTION) return null;
        File origen = chooser.getSelectedFile();
        try {
            return copiarAlProyecto(origen);
        } catch (IOException ex) {
            // Si no se puede copiar, se guarda la ruta original (el catálogo también la lee como archivo local).
            return origen.getAbsolutePath().replace('\\', '/');
        }
    }

    static String copiarAlProyecto(File origen) throws IOException {
        Path carpeta = new File(System.getProperty("user.dir"), CARPETA).toPath();
        Files.createDirectories(carpeta);
        String limpio = origen.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        String nombre = System.currentTimeMillis() + "_" + limpio;
        Files.copy(origen.toPath(), carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        return CARPETA + "/" + nombre;
    }
}

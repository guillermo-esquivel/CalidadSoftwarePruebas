package com.fca.calidad;

import java.sql.SQLException;

import com.fca.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.unitcrud.modelo.Usuario;
import com.fca.unitcrud.servicio.UsuarioServicio;

public class App {

    public static void main(String[] args) throws SQLException {
        if (args.length != 3) {
            throw new IllegalArgumentException(
                    "Uso: App <nombre> <correo> <contraseña>");
        }

        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario existente = dao.findUserByEmail(args[1]);
            if (existente != null) {
                System.out.printf("El correo ya está registrado (id: %d).%n", existente.getId());
                return;
            }

            Usuario creado = servicio.createUser(args[0], args[1], args[2]);
            if (creado == null) {
                throw new IllegalArgumentException("Los datos del usuario no son válidos.");
            }

            System.out.printf("Usuario insertado con id: %d.%n", creado.getId());
        }
    }
}

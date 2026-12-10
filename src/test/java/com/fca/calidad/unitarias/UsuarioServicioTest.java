package com.fca.calidad.unitarias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fca.unitcrud.dao.IDAOUsuario;
import com.fca.unitcrud.modelo.Usuario;
import com.fca.unitcrud.servicio.UsuarioServicio;

class UsuarioServicioTest {

    @Test
    void createUserConDatosValidosPersisteYRetornaUsuarioConId() {
        Map<Integer, Usuario> baseDeDatos = new HashMap<>();
        IDAOUsuario dao = mock(IDAOUsuario.class);

        when(dao.findUserByEmail(anyString())).thenAnswer(invocation -> {
            String email = invocation.getArgument(0);
            return baseDeDatos.values().stream()
                .filter(usuario -> usuario.getEmail().equals(email))
                .findFirst()
                .orElse(null);
        });
        when(dao.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            int id = baseDeDatos.size() + 1;
            baseDeDatos.put(id, usuario);
            return id;
        });

        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario creado = servicio.createUser("Ana Perez", "ana@example.com", "password123");

        assertThat(creado).isNotNull();
        assertThat(creado.getId()).isEqualTo(1);
        assertThat(creado.getNombre()).isEqualTo("Ana Perez");
        assertThat(creado.getEmail()).isEqualTo("ana@example.com");
        assertThat(creado.getPassword()).isEqualTo("password123");
        assertThat(baseDeDatos).containsOnlyKeys(1);
        assertThat(baseDeDatos.get(1)).isSameAs(creado);
    }

    @Test
    void createUserConCorreoExistenteRetornaUsuarioExistenteSinDuplicarlo() {
        Map<Integer, Usuario> baseDeDatos = new HashMap<>();
        Usuario existente = new Usuario("Ana Perez", "ana@example.com", "password123", 1);
        baseDeDatos.put(existente.getId(), existente);
        IDAOUsuario dao = mock(IDAOUsuario.class);

        when(dao.findUserByEmail(anyString())).thenAnswer(invocation -> {
            String email = invocation.getArgument(0);
            return baseDeDatos.values().stream()
                .filter(usuario -> usuario.getEmail().equals(email))
                .findFirst()
                .orElse(null);
        });
        when(dao.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            int id = baseDeDatos.size() + 1;
            baseDeDatos.put(id, usuario);
            return id;
        });

        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario resultado = servicio.createUser("Otro nombre", "ana@example.com", "claveDistinta");

        assertThat(resultado).isSameAs(existente);
        assertThat(baseDeDatos).containsOnlyKeys(1);
        verify(dao, never()).save(any(Usuario.class));
    }

    @Test
    void findUserByEmailConCorreoExistenteRetornaUsuario() {
        Usuario existente = new Usuario("Ana Perez", "ana@example.com", "password123", 1);
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findUserByEmail("ana@example.com")).thenReturn(existente);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario encontrado = servicio.findUserByEmail("ana@example.com");

        assertThat(encontrado).isSameAs(existente);
        verify(dao).findUserByEmail("ana@example.com");
    }

    @Test
    void findUserByEmailConCorreoInexistenteRetornaNull() {
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findUserByEmail("inexistente@example.com")).thenReturn(null);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario encontrado = servicio.findUserByEmail("inexistente@example.com");

        assertThat(encontrado).isNull();
        verify(dao).findUserByEmail("inexistente@example.com");
    }

    @Test
    void findUserByIdConIdExistenteRetornaUsuario() {
        Usuario existente = new Usuario("Ana Perez", "ana@example.com", "password123", 42);
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findById(42)).thenReturn(existente);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario encontrado = servicio.findUserById(42);

        assertThat(encontrado).isSameAs(existente);
        verify(dao).findById(42);
    }

    @Test
    void findUserByIdConIdInexistenteRetornaNull() {
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findById(404)).thenReturn(null);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario encontrado = servicio.findUserById(404);

        assertThat(encontrado).isNull();
        verify(dao).findById(404);
    }

    @Test
    void deleteUserConIdExistenteEliminaUsuarioDeLaBaseDeDatos() {
        Map<Integer, Usuario> baseDeDatos = new HashMap<>();
        Usuario existente = new Usuario("Ana Perez", "ana@example.com", "password123", 1);
        baseDeDatos.put(existente.getId(), existente);
        IDAOUsuario dao = mock(IDAOUsuario.class);

        when(dao.findById(anyInt())).thenAnswer(invocation -> {
            int id = invocation.getArgument(0);
            return baseDeDatos.get(id);
        });
        when(dao.deleteById(anyInt())).thenAnswer(invocation -> {
            int id = invocation.getArgument(0);
            return baseDeDatos.remove(id) != null;
        });

        UsuarioServicio servicio = new UsuarioServicio(dao);

        assertThat(baseDeDatos).hasSize(1);
        boolean eliminado = servicio.deleteUser(1);

        assertThat(eliminado).isTrue();
        assertThat(baseDeDatos).isEmpty();
    }
}

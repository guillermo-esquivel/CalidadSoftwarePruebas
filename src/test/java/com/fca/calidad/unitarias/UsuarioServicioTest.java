package com.fca.calidad.unitarias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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

        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario resultado = servicio.createUser("Otro nombre", "ana@example.com", "claveDistinta");

        assertThat(resultado).isSameAs(existente);
        assertThat(baseDeDatos).containsOnlyKeys(1);
        verify(dao, never()).save(any(Usuario.class));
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

        boolean eliminado = servicio.deleteUser(1);

        assertThat(eliminado).isTrue();
        assertThat(baseDeDatos).isEmpty();
    }

    @Test
    void deleteUserConIdInexistenteRetornaFalseSinEliminar() {
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findById(404)).thenReturn(null);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        boolean eliminado = servicio.deleteUser(404);

        assertThat(eliminado).isFalse();
        verify(dao, never()).deleteById(anyInt());
    }

    @Test
    void updateUserActualizaPasswordDeUsuarioExistente() {
        Usuario existente = new Usuario("Ana Perez", "ana@example.com", "password123", 1);
        Usuario cambios = new Usuario("Ana Perez", "ana@example.com", "nuevaClave123", 1);
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findById(1)).thenReturn(existente);
        when(dao.update(existente)).thenReturn(existente);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        Usuario actualizado = servicio.updateUser(cambios);

        assertThat(actualizado).isSameAs(existente);
        assertThat(actualizado.getPassword()).isEqualTo("nuevaClave123");
        verify(dao).update(existente);
    }

    @Test
    void updateUserConUsuarioInexistenteLanzaExcepcion() {
        Usuario cambios = new Usuario("Ana Perez", "ana@example.com", "nuevaClave123", 404);
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findById(404)).thenReturn(null);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        assertThatThrownBy(() -> servicio.updateUser(cambios))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("No existe un usuario con id: 404");
        verify(dao, never()).update(any(Usuario.class));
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
    void findAllUsersRetornaTodosLosUsuarios() {
        List<Usuario> usuarios = new ArrayList<>(List.of(
            new Usuario("Ana Perez", "ana@example.com", "password123", 1),
            new Usuario("Luis Lopez", "luis@example.com", "password456", 2)
        ));
        IDAOUsuario dao = mock(IDAOUsuario.class);
        when(dao.findAll()).thenReturn(usuarios);
        UsuarioServicio servicio = new UsuarioServicio(dao);

        List<Usuario> resultado = servicio.findAllUsers();

        assertThat(resultado).containsExactlyElementsOf(usuarios);
        verify(dao).findAll();
    }
}

package com.fca.calidad.integracion;

import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.IDatabaseTester;
import org.dbunit.JdbcDatabaseTester;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.operation.DatabaseOperation;

import com.fca.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.unitcrud.modelo.Usuario;
import com.fca.unitcrud.servicio.UsuarioServicio;

public class UsuarioServicioIntegrationTest extends DBTestCase {

    private static final String DATASET =
            "/com/fca/calidad/integracion/UsuarioServicioIntegrationTest.xml";
    private static final int ID_USUARIO_FIXTURE = 900001;

    @Override
    protected IDatabaseTester newDatabaseTester() throws Exception {
        return new JdbcDatabaseTester(
                "com.mysql.cj.jdbc.Driver",
                "jdbc:mysql://localhost:3307/calidadSoftware2026",
                "root",
                "123456");
    }

    @Override
    protected IDataSet getDataSet() throws Exception {
        return new FlatXmlDataSetBuilder().build(getClass().getResourceAsStream(DATASET));
    }

    @Override
    protected DatabaseOperation getSetUpOperation() {
        return DatabaseOperation.REFRESH;
    }

    @Override
    protected DatabaseOperation getTearDownOperation() {
        return DatabaseOperation.DELETE;
    }

    private void assertTablaIgualA(String nombreTabla) throws Exception {
        IDataSet dataSetEsperado = getDataSet();
        IDataSet dataSetActual = getConnection().createDataSet(new String[] {nombreTabla});

        Assertion.assertEquals(
                dataSetEsperado.getTable(nombreTabla),
                dataSetActual.getTable(nombreTabla));
    }

    public void testBaseDeDatosCoincideConLaFixtureXml() throws Exception {
        assertTablaIgualA("Usuario");
    }

    public void testCreateUserPersisteUsuarioEnLaBaseDeDatos() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario creado = null;
            try {
                creado = servicio.createUser(
                        "Ana Integracion", "ana.integracion@example.com", "password123");

                assertNotNull(creado);
                assertTrue(creado.getId() > 0);
                assertEquals("Ana Integracion", creado.getNombre());
                assertEquals(creado.getId(), dao.findUserByEmail(
                        "ana.integracion@example.com").getId());
            } finally {
                if (creado != null) {
                    servicio.deleteUser(creado.getId());
                }
            }
        }
    }

    public void testCreateUserConEmailExistenteRetornaElUsuarioExistente() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            Usuario resultado = servicio.createUser(
                    "Otro nombre", "fixture.integracion@example.com", "password456");

            assertNotNull(resultado);
            assertEquals(ID_USUARIO_FIXTURE, resultado.getId());
            assertEquals("Usuario Fixture", resultado.getNombre());
        }
    }

    public void testFindAllUsersRetornaUsuariosDeLaBaseDeDatos() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            assertTrue(servicio.findAllUsers().stream()
                    .anyMatch(usuario -> usuario.getId() == ID_USUARIO_FIXTURE));
        }
    }

    public void testFindUserByEmailRetornaUsuarioCoincidente() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            Usuario encontrado = servicio.findUserByEmail("fixture.integracion@example.com");

            assertNotNull(encontrado);
            assertEquals(ID_USUARIO_FIXTURE, encontrado.getId());
            assertEquals("Usuario Fixture", encontrado.getNombre());
        }
    }

    public void testFindUserByIdRetornaUsuarioCoincidente() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            Usuario encontrado = servicio.findUserById(ID_USUARIO_FIXTURE);

            assertNotNull(encontrado);
            assertEquals("fixture.integracion@example.com", encontrado.getEmail());
            assertEquals("Usuario Fixture", encontrado.getNombre());
        }
    }

    public void testUpdateUserActualizaNombreYPassword() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario actualizado = servicio.updateUser(new Usuario(
                    "Usuario Actualizado",
                    "fixture.integracion@example.com",
                    "passwordNueva",
                    ID_USUARIO_FIXTURE));

            assertEquals("Usuario Actualizado", actualizado.getNombre());
            assertEquals("passwordNueva", actualizado.getPassword());
            assertEquals("Usuario Actualizado",
                    servicio.findUserById(ID_USUARIO_FIXTURE).getNombre());
        }
    }

    public void testDeleteUserEliminaElRegistroDeLaBaseDeDatos() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            assertTrue(servicio.deleteUser(ID_USUARIO_FIXTURE));
            assertNull(servicio.findUserById(ID_USUARIO_FIXTURE));
            assertFalse(servicio.deleteUser(ID_USUARIO_FIXTURE));
        }
    }
}

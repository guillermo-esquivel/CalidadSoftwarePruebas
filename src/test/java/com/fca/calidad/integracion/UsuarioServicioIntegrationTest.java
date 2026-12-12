package com.fca.calidad.integracion;

import org.dbunit.Assertion;
import org.dbunit.DBTestCase;
import org.dbunit.IDatabaseTester;
import org.dbunit.JdbcDatabaseTester;
import org.dbunit.database.QueryDataSet;
import org.dbunit.dataset.IDataSet;
import org.dbunit.dataset.xml.FlatXmlDataSetBuilder;
import org.dbunit.operation.DatabaseOperation;

import com.fca.unitcrud.dao.DAOUsuarioMySQL;
import com.fca.unitcrud.modelo.Usuario;
import com.fca.unitcrud.servicio.UsuarioServicio;

public class UsuarioServicioIntegrationTest extends DBTestCase {

    private static final String DATASET =
            "/com/fca/calidad/integracion/UsuarioServicioIntegrationTest.xml";
    private static final String DATASET_CREATE_EXPECTED =
            "/com/fca/calidad/integracion/UsuarioServicioIntegrationTestCreateExpected.xml";
    private static final String DATASET_UPDATE_EXPECTED =
            "/com/fca/calidad/integracion/UsuarioServicioIntegrationTestUpdateExpected.xml";
    private static final int ID_USUARIO_FIXTURE = 900001;
    private static final String EMAIL_USUARIO_CREADO = "ana.integracion@example.com";

    @Override
    protected IDatabaseTester newDatabaseTester() throws Exception {
        return new JdbcDatabaseTester(
                "com.mysql.cj.jdbc.Driver",
                System.getenv().getOrDefault(
                        "MYSQL_URL",
                        "jdbc:mysql://localhost:3307/calidadSoftware2026"),
                System.getenv().getOrDefault("MYSQL_USER", "root"),
                System.getenv().getOrDefault("MYSQL_PASSWORD", "123456"));
    }

    @Override
    protected IDataSet getDataSet() throws Exception {
        return loadDataSet(DATASET);
    }

    @Override
    protected DatabaseOperation getSetUpOperation() {
        return DatabaseOperation.REFRESH;
    }

    @Override
    protected DatabaseOperation getTearDownOperation() {
        return DatabaseOperation.DELETE;
    }

    private IDataSet loadDataSet(String resource) throws Exception {
        return new FlatXmlDataSetBuilder()
                .build(getClass().getResourceAsStream(resource));
    }

    private void assertTablaIgualA(String dataset, String nombreTabla) throws Exception {
        IDataSet dataSetEsperado = loadDataSet(dataset);
        IDataSet dataSetActual = getConnection().createDataSet(new String[] {nombreTabla});

        Assertion.assertEquals(
                dataSetEsperado.getTable(nombreTabla),
                dataSetActual.getTable(nombreTabla));
    }

    private void assertUsuarioCreadoIgualAXml() throws Exception {
        IDataSet dataSetEsperado = loadDataSet(DATASET_CREATE_EXPECTED);
        QueryDataSet dataSetActual = new QueryDataSet(getConnection());
        dataSetActual.addTable(
                "Usuario",
                "SELECT nombre, email, password FROM Usuario WHERE email = '"
                        + EMAIL_USUARIO_CREADO + "'");

        Assertion.assertEquals(
                dataSetEsperado.getTable("Usuario"),
                dataSetActual.getTable("Usuario"));
    }

    public void testCreateUserPersisteUsuarioComparandoConXml() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario creado = null;
            try {
                creado = servicio.createUser(
                        "Ana Integracion", EMAIL_USUARIO_CREADO, "password123");

                assertNotNull(creado);
                assertTrue(creado.getId() > 0);
                assertUsuarioCreadoIgualAXml();
            } finally {
                if (creado != null) {
                    servicio.deleteUser(creado.getId());
                }
            }
        }
    }

    public void testDeleteUserEliminaRegistroComparandoConXml() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            int idUsuario = dao.save(new Usuario(
                    "Usuario Para Borrar",
                    "borrar.integracion@example.com",
                    "password123"));
            try {
                assertTrue(servicio.deleteUser(idUsuario));
                assertNull(servicio.findUserById(idUsuario));
                assertTablaIgualA(DATASET, "Usuario");
            } finally {
                servicio.deleteUser(idUsuario);
            }
        }
    }

    public void testUpdateUserActualizaPasswordComparandoConXml() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario actualizado = servicio.updateUser(new Usuario(
                    "Usuario Fixture",
                    "fixture.integracion@example.com",
                    "passwordNueva",
                    ID_USUARIO_FIXTURE));

            assertEquals("passwordNueva", actualizado.getPassword());
            assertTablaIgualA(DATASET_UPDATE_EXPECTED, "Usuario");
        }
    }

    public void testFindUserByEmailRetornaUsuarioComparandoConXml() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);
            Usuario encontrado = servicio.findUserByEmail("fixture.integracion@example.com");

            assertNotNull(encontrado);
            assertEquals(ID_USUARIO_FIXTURE, encontrado.getId());
            assertTablaIgualA(DATASET, "Usuario");
        }
    }

    public void testFindAllUsersRetornaUsuariosComparandoConXml() throws Exception {
        try (DAOUsuarioMySQL dao = new DAOUsuarioMySQL()) {
            UsuarioServicio servicio = new UsuarioServicio(dao);

            assertEquals(1, servicio.findAllUsers().size());
            assertTablaIgualA(DATASET, "Usuario");
        }
    }
}

package com.fca.calidad.funcionales;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

class UsuarioCrudSeleniumTest {

    private static final String URL_POR_DEFECTO =
            "https://mern-crud-mpfr.onrender.com/";
    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(20);

    private WebDriver driver;
    private WebDriverWait wait;
    private String correoPrueba;
    private Set<String> correosPrueba;

    @BeforeEach
    void abrirChrome() {
        ChromeOptions opciones = new ChromeOptions();
        opciones.addArguments("--window-size=1366,768");
        if (Boolean.getBoolean("selenium.headless")) {
            opciones.addArguments("--headless=new");
        }

        driver = new ChromeDriver(opciones);
        driver.manage().timeouts().implicitlyWait(Duration.ZERO);
        wait = new WebDriverWait(driver, TIEMPO_ESPERA);
        correosPrueba = new LinkedHashSet<>();
        correoPrueba = nuevoCorreoPrueba();
        driver.get(System.getProperty("selenium.baseUrl", URL_POR_DEFECTO));
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//button[normalize-space()='Add New']")));
    }

    @AfterEach
    void limpiarUsuarioDePruebaYCerrarChrome() {
        if (driver == null) {
            return;
        }

        try {
            cerrarConfirmacionDeBorradoSiEstaAbierta();
            cerrarModalActivo();
            for (String correo : correosPrueba) {
                while (!filasConCorreo(correo).isEmpty()) {
                    int filasAntesDeEliminar = filasConCorreo(correo).size();
                    WebElement fila = filasConCorreo(correo).get(0);
                    fila.findElement(By.xpath(".//button[normalize-space()='Delete']")).click();
                    wait.until(ExpectedConditions.elementToBeClickable(
                            By.xpath("//button[normalize-space()='Yes']"))).click();
                    wait.until(d -> filasConCorreo(correo).size() < filasAntesDeEliminar);
                }
            }
        } finally {
            driver.quit();
        }
    }

    @Test
    void crearUsuarioConDatosValidos() {
        abrirFormularioDeAlta();
        enviarFormulario("Usuario Selenium", correoPrueba, "30");

        WebElement filaCreada = wait.until(d -> {
            List<WebElement> filas = filasConCorreo(correoPrueba);
            return filas.size() == 1 ? filas.get(0) : null;
        });
        List<WebElement> celdas = filaCreada.findElements(By.tagName("td"));

        assertEquals("Usuario Selenium", celdas.get(0).getText());
        assertEquals(correoPrueba, celdas.get(1).getText());
        assertEquals("30", celdas.get(2).getText());
        assertEquals("m", celdas.get(3).getText());
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active .ui.success.message")))
                .getText().contains("Successfully added!"));
    }

    @Test
    void noPermiteCrearUsuarioConCorreoYaRegistrado() {
        abrirFormularioDeAlta();
        enviarFormulario("Usuario Selenium", correoPrueba, "30");
        wait.until(d -> filasConCorreo(correoPrueba).size() == 1);

        enviarFormulario("Segundo Usuario", correoPrueba, "31");

        WebElement aviso = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active .ui.warning.message")));
        assertTrue(aviso.getText().contains("email is already taken"));
        assertEquals(1, filasConCorreo(correoPrueba).size(),
                "No debe aparecer una segunda fila con el mismo correo");
    }

    @Test
    void actualizarUsuarioConDatosValidos() {
        crearUsuario("Usuario Original", correoPrueba, "30");
        WebElement modal = abrirEdicion(correoPrueba, "Usuario Original");
        WebElement campoNombre =
                modal.findElement(By.cssSelector("input[placeholder='Elon Musk']"));
        campoNombre.clear();
        campoNombre.sendKeys("Usuario Actualizado");
        assertEquals("Usuario Actualizado", campoNombre.getDomProperty("value"));
        modal.findElement(By.xpath(".//button[normalize-space()='Save']")).click();

        WebElement filaActualizada = wait.until(d -> {
            List<WebElement> filas = filasConCorreo(correoPrueba);
            return filas.size() == 1
                    && "Usuario Actualizado".equals(
                            filas.get(0).findElements(By.tagName("td")).get(0).getText())
                    ? filas.get(0) : null;
        });
        assertEquals(correoPrueba,
                filaActualizada.findElements(By.tagName("td")).get(1).getText());
        assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active .ui.success.message")))
                .getText().contains("Successfully updated!"));
    }

    @Test
    void noActualizaUsuarioCuandoElCorreoYaPerteneceAOtro() {
        String segundoCorreo = nuevoCorreoPrueba();
        crearUsuario("Usuario Original", correoPrueba, "30");
        crearUsuario("Otro Usuario", segundoCorreo, "31");

        WebElement modal = abrirEdicion(correoPrueba, "Usuario Original");
        WebElement campoCorreo =
                modal.findElement(By.cssSelector("input[placeholder='elonmusk@tesla.com']"));
        campoCorreo.clear();
        campoCorreo.sendKeys(segundoCorreo);
        assertEquals(segundoCorreo, campoCorreo.getDomProperty("value"));
        modal.findElement(By.xpath(".//button[normalize-space()='Save']")).click();

        WebElement aviso = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active .ui.warning.message")));
        assertTrue(aviso.getText().contains("email is already taken"));
        assertEquals("Usuario Original", celdasDeFila(correoPrueba).get(0).getText());
        assertEquals("Otro Usuario", celdasDeFila(segundoCorreo).get(0).getText());
    }

    @Test
    void borrarUsuarioAlConfirmar() {
        crearUsuario("Usuario Para Borrar", correoPrueba, "30");

        solicitarBorrado(correoPrueba, true);

        boolean usuarioBorrado = wait.until(d -> filasConCorreo(correoPrueba).isEmpty());
        assertTrue(usuarioBorrado);
    }

    @Test
    void conservaUsuarioAlCancelarElBorrado() {
        crearUsuario("Usuario Conservado", correoPrueba, "30");

        solicitarBorrado(correoPrueba, false);

        assertEquals("Usuario Conservado", celdasDeFila(correoPrueba).get(0).getText());
    }

    @Test
    void findUsuarioExistenteApareceEnLaTabla() {
        crearUsuario("Usuario Encontrado", correoPrueba, "30");

        List<WebElement> celdas = celdasDeFila(correoPrueba);
        assertEquals("Usuario Encontrado", celdas.get(0).getText());
        assertEquals(correoPrueba, celdas.get(1).getText());
    }

    @Test
    void findUsuarioInexistenteNoApareceEnLaTabla() {
        crearUsuario("Usuario Existente", correoPrueba, "30");
        String correoInexistente = nuevoCorreoPrueba();

        assertTrue(filasConCorreo(correoInexistente).isEmpty());
    }

    private String nuevoCorreoPrueba() {
        String correo = "selenium" + UUID.randomUUID().toString().substring(0, 8)
                + "@example.com";
        correosPrueba.add(correo);
        return correo;
    }

    private void crearUsuario(String nombre, String correo, String edad) {
        abrirFormularioDeAlta();
        enviarFormulario(nombre, correo, edad);
        esperarFilaConCorreo(correo);
        cerrarModalActivo();
    }

    private WebElement abrirEdicion(String correo, String nombreEsperado) {
        esperarFilaConCorreo(correo)
                .findElement(By.xpath(".//button[normalize-space()='Edit']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active")));
        wait.until(d -> nombreEsperado.equals(d.findElement(By.cssSelector(
                ".ui.modal.active input[placeholder='Elon Musk']")).getDomProperty("value")));
        return driver.findElement(By.cssSelector(".ui.modal.active"));
    }

    private void solicitarBorrado(String correo, boolean confirmar) {
        esperarFilaConCorreo(correo)
                .findElement(By.xpath(".//button[normalize-space()='Delete']")).click();
        String textoBoton = confirmar ? "Yes" : "No";
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='" + textoBoton + "']"))).click();
        if (!confirmar) {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(
                    By.xpath("//button[normalize-space()='No']")));
        }
    }

    private List<WebElement> celdasDeFila(String correo) {
        return esperarFilaConCorreo(correo).findElements(By.tagName("td"));
    }

    private WebElement esperarFilaConCorreo(String correo) {
        return wait.until(d -> {
            List<WebElement> filas = filasConCorreo(correo);
            return filas.size() == 1 ? filas.get(0) : null;
        });
    }

    private void abrirFormularioDeAlta() {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='Add New']"))).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active input[placeholder='Elon Musk']")));
    }

    private void enviarFormulario(String nombre, String email, String edad) {
        WebElement modal = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".ui.modal.active")));
        WebElement campoNombre =
                modal.findElement(By.cssSelector("input[placeholder='Elon Musk']"));
        WebElement campoCorreo =
                modal.findElement(By.cssSelector("input[placeholder='elonmusk@tesla.com']"));
        WebElement campoEdad = modal.findElement(By.cssSelector("input[type='number']"));
        campoNombre.sendKeys(nombre);
        campoCorreo.sendKeys(email);
        campoEdad.sendKeys(edad);
        modal.findElement(By.cssSelector("[role='listbox']")).click();
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//div[@role='option' and normalize-space()='Male']"))).click();

        assertEquals(nombre, campoNombre.getDomProperty("value"));
        assertEquals(email, campoCorreo.getDomProperty("value"));
        assertEquals(edad, campoEdad.getDomProperty("value"));
        modal.findElement(By.xpath(".//button[normalize-space()='Add']")).click();
    }

    private List<WebElement> filasConCorreo(String correo) {
        return driver.findElements(By.xpath(
                "//table//tbody/tr[td[normalize-space()='" + correo + "']]"));
    }

    private void cerrarConfirmacionDeBorradoSiEstaAbierta() {
        List<WebElement> botonesCancelar =
                driver.findElements(By.xpath("//button[normalize-space()='No']"));
        if (!botonesCancelar.isEmpty() && botonesCancelar.get(0).isDisplayed()) {
            botonesCancelar.get(0).click();
            wait.until(ExpectedConditions.invisibilityOfElementLocated(
                    By.xpath("//button[normalize-space()='No']")));
        }
    }

    private void cerrarModalActivo() {
        List<WebElement> botonesCerrar =
                driver.findElements(By.cssSelector(".ui.modal.active .close.icon"));
        if (!botonesCerrar.isEmpty()) {
            botonesCerrar.get(0).click();
            wait.until(ExpectedConditions.invisibilityOfElementLocated(
                    By.cssSelector(".ui.modal.active")));
        }
    }
}

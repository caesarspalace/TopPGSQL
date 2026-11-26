package speco.toppgsql;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Properties;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class FXMLPropertiesController implements Initializable {

    // Ajusta esta ruta al nombre/ubicación exacta usada en ReadProperties.java
    private static final String RUTA_PROPERTIES = System.getProperty("cat.file");

    @FXML private TextField txtPool;
    @FXML private TextField txtMaxConexiones;
    @FXML private TextField txtLatido;
  
    @FXML private ComboBox<String> cmbConexionIndex;
    @FXML private TextField txtNombre;
    @FXML private TextField txtRdbms;
    @FXML private TextField txtDriver;
    @FXML private TextField txtUrl;
    @FXML private TextField txtUser;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblEstado;
    @FXML private Button btnGuardar;
    private final Properties props = new Properties();
    private int indiceActual = 1;
    private String claveOriginalCargada = "";
    private boolean passwordModificado = false;
    private boolean yaExistiaEncriptada = false;
    private boolean conexionValidada = false;
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cargarArchivoProperties();
        inicializarComboConexiones();

        cmbConexionIndex.getSelectionModel().selectedIndexProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.intValue() >= 0) {
                guardarConexionEnMemoria(indiceActual);
                indiceActual = newVal.intValue() + 1;
                cargarConexionEnFormulario(indiceActual);
            }
        });
    }

    private void cargarArchivoProperties() {
        try (FileInputStream fis = new FileInputStream(RUTA_PROPERTIES)) {
            props.load(fis);
        } catch (IOException e) {
            // Si aún no existe el archivo, se inicializan valores por defecto
            props.setProperty("pool", "2");
            props.setProperty("maxconexiones", "2");
            props.setProperty("latido", "0");
        }

        txtPool.setText(props.getProperty("pool", "2"));
        txtMaxConexiones.setText(props.getProperty("maxconexiones", "2"));
        txtLatido.setText(props.getProperty("latido", "0"));
        
    }

    private void inicializarComboConexiones() {
        cmbConexionIndex.getItems().clear();
        int totalPool = 1;
        try {
            totalPool = Math.max(1, Integer.parseInt(txtPool.getText().trim()));
        } catch (NumberFormatException ignored) {
        }

        for (int i = 1; i <= totalPool; i++) {
            String nombre = props.getProperty("nombre_" + i, "Conexión " + i);
            cmbConexionIndex.getItems().add(i + " - " + nombre);
        }

        indiceActual = 1;
        cmbConexionIndex.getSelectionModel().select(0);
        cargarConexionEnFormulario(indiceActual);
    }
    private void marcarPendienteDePrueba() {
    conexionValidada = false;
    if (btnGuardar != null) {
        btnGuardar.setDisable(true);
    }
    if (lblEstado != null) {
        lblEstado.setStyle("-fx-text-fill: #f59e0b;");
        lblEstado.setText("Cambios sin validar: probá la conexión antes de guardar.");
    }
}
private void configurarListenersEdicion() {
    txtDriver.textProperty().addListener((obs, o, n) -> marcarPendienteDePrueba());
    txtUrl.textProperty().addListener((obs, o, n) -> marcarPendienteDePrueba());
    txtUser.textProperty().addListener((obs, o, n) -> marcarPendienteDePrueba());
    txtPassword.textProperty().addListener((obs, o, n) -> {
        passwordModificado = true;
        marcarPendienteDePrueba();
    });
}
    private void cargarConexionEnFormulario(int idx) {
    txtNombre.setText(props.getProperty("nombre_" + idx, ""));
    txtRdbms.setText(props.getProperty("rdbms_" + idx, "postgres"));
    txtDriver.setText(props.getProperty("driver_" + idx, "org.postgresql.Driver"));
    txtUrl.setText(props.getProperty("url_" + idx, "jdbc:postgresql://localhost:5432/postgres"));
    txtUser.setText(props.getProperty("user_" + idx, "postgres"));

    String passExistente = props.getProperty("password_" + idx);
    String claveExistente = props.getProperty("clave_" + idx);

    if (passExistente != null && !passExistente.isEmpty()) {
        // Ya existía y está encriptada en password_<n>
        yaExistiaEncriptada = true;
        claveOriginalCargada = passExistente;
        txtPassword.setText(passExistente);
    } else {
        yaExistiaEncriptada = false;
        claveOriginalCargada = claveExistente != null ? claveExistente : "";
        txtPassword.setText(claveOriginalCargada);
    }

    passwordModificado = false;
}

    private void guardarConexionEnMemoria(int idx) {
    props.setProperty("nombre_" + idx, txtNombre.getText().trim());
    props.setProperty("rdbms_" + idx, txtRdbms.getText().trim());
    props.setProperty("driver_" + idx, txtDriver.getText().trim());
    props.setProperty("url_" + idx, txtUrl.getText().trim());
    props.setProperty("user_" + idx, txtUser.getText().trim());

    String valorActual = txtPassword.getText();

    if (yaExistiaEncriptada && !passwordModificado) {
        // Se mantiene intacta en password_<n>
        props.setProperty("password_" + idx, claveOriginalCargada);
        props.remove("clave_" + idx);
    } else if (yaExistiaEncriptada && passwordModificado && valorActual.equals(claveOriginalCargada)) {
        // Sigue coincidiendo con la encriptada original
        props.setProperty("password_" + idx, claveOriginalCargada);
        props.remove("clave_" + idx);
    } else {
        // Conexión nueva o clave modificada: se guarda en clave_<n>
        props.setProperty("clave_" + idx, valorActual);
        props.remove("password_" + idx);
    }

    int listIdx = idx - 1;
    if (listIdx >= 0 && listIdx < cmbConexionIndex.getItems().size()) {
        String label = txtNombre.getText().trim().isEmpty() ? "Conexión " + idx : txtNombre.getText().trim();
        cmbConexionIndex.getItems().set(listIdx, idx + " - " + label);
    }
}
private String obtenerClaveInicial(int idx) {
    String claveNueva = props.getProperty("clave_" + idx);
    if (claveNueva != null && !claveNueva.isEmpty()) {
        return claveNueva;
    }
    return props.getProperty("password_" + idx, "");
}


    @FXML
    private void handleAgregarConexion() {
        guardarConexionEnMemoria(indiceActual);
        int nuevoIdx = cmbConexionIndex.getItems().size() + 1;
        txtPool.setText(String.valueOf(nuevoIdx));
        cmbConexionIndex.getItems().add(nuevoIdx + " - Nueva");
        cmbConexionIndex.getSelectionModel().select(nuevoIdx - 1);
    }

    @FXML
    private void handleGuardar() {
        guardarConexionEnMemoria(indiceActual);

        props.setProperty("pool", txtPool.getText().trim());
        props.setProperty("maxconexiones", txtMaxConexiones.getText().trim());
        props.setProperty("latido", txtLatido.getText().trim());

        try (FileOutputStream fos = new FileOutputStream(RUTA_PROPERTIES)) {
            // Properties.store() escapa automáticamente ':' como '\:' igual que en tu archivo
            props.store(fos, null);
            lblEstado.setStyle("-fx-text-fill: #4ade80;");
            lblEstado.setText("Archivo guardado correctamente.");
        } catch (IOException e) {
            lblEstado.setStyle("-fx-text-fill: #f87171;");
            lblEstado.setText("Error al guardar: " + e.getMessage());
        }
    }
}
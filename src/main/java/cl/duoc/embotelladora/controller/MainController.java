package cl.duoc.embotelladora.controller;

import cl.duoc.embotelladora.App;
import cl.duoc.embotelladora.dao.PersistenciaException;
import cl.duoc.embotelladora.model.AguaEmbotellada;
import cl.duoc.embotelladora.model.BebidaCarbonatada;
import cl.duoc.embotelladora.model.BebidaNatural;
import cl.duoc.embotelladora.model.Producto;
import cl.duoc.embotelladora.repository.DespachoRepository;
import cl.duoc.embotelladora.repository.ProductoRepository;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainController {

    private ProductoRepository productoRepository;
    private DespachoRepository despachoRepository;

    private final List<Producto> todosLosProductos = new ArrayList<>();
    private final ObservableList<Producto> listaVisible = FXCollections.observableArrayList();
    private Producto enEdicion;

    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtNombre;
    @FXML private TextField txtPrecioBase;
    @FXML private TextField txtStock;
    @FXML private TextField txtVolumenMl;

    @FXML private TextField txtNivelGas;
    @FXML private TextField txtSabor;
    @FXML private TextField txtPorcentajeFruta;
    @FXML private CheckBox chkConservantes;
    @FXML private ComboBox<String> cbTipoAgua;
    @FXML private TextField txtOrigen;

    @FXML private Button btnRegistrar;
    @FXML private Button btnCancelar;

    @FXML private TextField txtBuscar;
    @FXML private TableView<Producto> tablaProductos;
    @FXML private TableColumn<Producto, String> colCodigo;
    @FXML private TableColumn<Producto, String> colNombre;
    @FXML private TableColumn<Producto, String> colTipo;
    @FXML private TableColumn<Producto, String> colPrecioBase;
    @FXML private TableColumn<Producto, String> colPrecioFinal;
    @FXML private TableColumn<Producto, Integer> colStock;
    @FXML private TableColumn<Producto, String> colDescripcion;

    @FXML private TextField txtProdUnidades;
    @FXML private TextField txtProdCajas;
    @FXML private TextField txtProdUdsCaja;
    @FXML private Label lblMensaje;

    @FXML
    private void initialize() {
        cbTipo.setItems(FXCollections.observableArrayList(
                BebidaCarbonatada.TIPO, BebidaNatural.TIPO, AguaEmbotellada.TIPO));
        cbTipo.valueProperty().addListener((obs, ant, actual) -> actualizarCamposPorTipo());

        cbTipoAgua.setItems(FXCollections.observableArrayList(
                AguaEmbotellada.TIPO_PURIFICADA,
                AguaEmbotellada.TIPO_MINERAL,
                AguaEmbotellada.TIPO_SABORIZADA));

        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colPrecioBase.setCellValueFactory(new PropertyValueFactory<>("precioBaseFormateado"));
        colPrecioFinal.setCellValueFactory(new PropertyValueFactory<>("precioFinalFormateado"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcionDetalle"));

        tablaProductos.setItems(listaVisible);
        tablaProductos.setPlaceholder(new Label("No hay productos para mostrar."));

        txtBuscar.textProperty().addListener((obs, ant, nuevoTexto) -> filtrarTabla(nuevoTexto));

        limpiarFormulario();
    }

    public void inicializarDatos(ProductoRepository productoRepository, DespachoRepository despachoRepository) {
        this.productoRepository = productoRepository;
        this.despachoRepository = despachoRepository;
        cargarTabla();
    }


    @FXML
    private void onRegistrar() {
        Producto producto;
        try {
            producto = crearDesdeFormulario();
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
            return;
        }

        try {
            if (enEdicion == null) {
                productoRepository.registrar(producto);
                mostrarExito("Producto " + producto.getCodigo() + " registrado correctamente.");
            } else {
                productoRepository.actualizar(producto);
                mostrarExito("Producto " + producto.getCodigo() + " actualizado correctamente.");
            }
            cargarTabla();
            limpiarFormulario();
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onEditar() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un producto de la tabla para editar.");
            return;
        }

        enEdicion = seleccionado;
        cbTipo.setValue(seleccionado.getTipo());
        cbTipo.setDisable(true);
        txtCodigo.setText(seleccionado.getCodigo());
        txtCodigo.setDisable(true);
        txtNombre.setText(seleccionado.getNombre());
        double precio = seleccionado.getPrecioUnitario();
        txtPrecioBase.setText(precio == Math.floor(precio) ? String.valueOf((long) precio) : String.valueOf(precio));
        txtStock.setText(String.valueOf(seleccionado.getStock()));
        txtVolumenMl.setText(String.valueOf(seleccionado.getVolumenMl()));

        if (seleccionado instanceof BebidaCarbonatada) {
            BebidaCarbonatada bc = (BebidaCarbonatada) seleccionado;
            txtNivelGas.setText(String.valueOf(bc.getNivelGasificacion()));
            txtSabor.setText(bc.getSabor());
        } else if (seleccionado instanceof BebidaNatural) {
            BebidaNatural bn = (BebidaNatural) seleccionado;
            txtPorcentajeFruta.setText(String.valueOf(bn.getPorcentajeFruta()));
            chkConservantes.setSelected(bn.isContieneConservantes());
        } else if (seleccionado instanceof AguaEmbotellada) {
            AguaEmbotellada ae = (AguaEmbotellada) seleccionado;
            cbTipoAgua.setValue(ae.getTipoAgua());
            txtOrigen.setText(ae.getOrigen());
        }

        btnRegistrar.setText("Guardar cambios");
        btnCancelar.setDisable(false);
        mostrarInfo("Editando " + seleccionado.getCodigo() + ". Modifica los datos y presiona Guardar cambios.");
    }

    @FXML
    private void onCancelar() {
        limpiarFormulario();
        mostrarInfo("Edicion cancelada.");
    }

    @FXML
    private void onEliminar() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un producto de la tabla para eliminar.");
            return;
        }
        try {
            productoRepository.eliminar(seleccionado.getCodigo());
            if (enEdicion != null && enEdicion.getCodigo().equals(seleccionado.getCodigo())) {
                limpiarFormulario();
            }
            cargarTabla();
            mostrarExito("Producto " + seleccionado.getCodigo() + " eliminado correctamente.");
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }


    @FXML
    private void onSumarUnidades() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un producto de la tabla para sumar produccion.");
            return;
        }
        try {
            int unidades = leerEntero(txtProdUnidades.getText(), "Unidades: debe ser un numero entero positivo.");
            productoRepository.agregarStock(seleccionado.getCodigo(), unidades);
            txtProdUnidades.clear();
            cargarTabla();
            mostrarExito("Se sumaron " + unidades + " unidades a " + seleccionado.getCodigo() + ".");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onSumarPorCajas() {
        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un producto de la tabla para sumar produccion por cajas.");
            return;
        }
        try {
            int cajas = leerEntero(txtProdCajas.getText(), "Cajas: debe ser un numero entero positivo.");
            int udsPorCaja = leerEntero(txtProdUdsCaja.getText(), "Uds/caja: debe ser un numero entero positivo.");
            productoRepository.agregarStockPorCajas(seleccionado.getCodigo(), cajas, udsPorCaja);
            txtProdCajas.clear();
            txtProdUdsCaja.clear();
            cargarTabla();
            mostrarExito("Se sumaron " + (cajas * udsPorCaja) + " unidades (" + cajas + " cajas) a "
                    + seleccionado.getCodigo() + ".");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }


    @FXML
    private void onAbrirDespachos() {
        try {
            if (enEdicion != null) {
                limpiarFormulario();
            }
            FXMLLoader loader = new FXMLLoader(App.class.getResource("view/despacho-view.fxml"));
            Scene scene = new Scene(loader.load());

            DespachoController controller = loader.getController();
            controller.inicializarDatos(despachoRepository, productoRepository);

            Stage ventanaDespachos = new Stage();
            ventanaDespachos.setTitle("Embotelladora Los Andes — Despachos y Clientes");
            ventanaDespachos.initOwner(tablaProductos.getScene().getWindow());
            ventanaDespachos.initModality(Modality.APPLICATION_MODAL);
            ventanaDespachos.setScene(scene);
            ventanaDespachos.showAndWait();

            // Al cerrar la vista secundaria, recargamos el inventario por si se confirmo un despacho
            cargarTabla();
            if (controller.isHuboCambiosStock()) {
                mostrarExito("Inventario actualizado tras confirmar un despacho.");
            }
        } catch (IOException e) {
            mostrarError("No se pudo abrir la ventana de despachos: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- apoyo interno

    private void cargarTabla() {
        try {
            todosLosProductos.clear();
            todosLosProductos.addAll(productoRepository.listarProductos());
            filtrarTabla(txtBuscar.getText());
        } catch (PersistenciaException e) {
            todosLosProductos.clear();
            listaVisible.clear();
            mostrarError("Error al leer productos: " + e.getMessage());
        }
    }

    private void filtrarTabla(String texto) {
        String filtro = (texto == null) ? "" : texto.trim().toLowerCase();
        listaVisible.clear();

        for (Producto p : todosLosProductos) {
            boolean coincideCodigo = p.getCodigo().toLowerCase().contains(filtro);
            boolean coincideNombre = p.getNombre().toLowerCase().contains(filtro);
            boolean coincideTipo = p.getTipo().toLowerCase().contains(filtro);

            if (filtro.isEmpty() || coincideCodigo || coincideNombre || coincideTipo) {
                listaVisible.add(p);
            }
        }
    }

    private Producto crearDesdeFormulario() {
        String tipo = cbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("Selecciona el tipo de bebida.");
        }
        String codigo = txtCodigo.getText();
        String nombre = txtNombre.getText();
        double precioBase = leerDecimal(txtPrecioBase.getText(), "Precio base: debe ser un numero valido.");
        int stock = leerEntero(txtStock.getText(), "Stock inicial: debe ser un numero entero.");
        int volumenMl = leerEntero(txtVolumenMl.getText(), "Volumen (ml): debe ser un numero entero.");

        if (BebidaCarbonatada.TIPO.equals(tipo)) {
            double nivelGas = leerDecimal(txtNivelGas.getText(), "Nivel de gas: debe ser un numero valido.");
            return new BebidaCarbonatada(codigo, nombre, precioBase, stock, volumenMl, nivelGas, txtSabor.getText());
        }
        if (BebidaNatural.TIPO.equals(tipo)) {
            double pctFruta = leerDecimal(txtPorcentajeFruta.getText(), "% Fruta: debe ser un numero entre 1 y 100.");
            return new BebidaNatural(codigo, nombre, precioBase, stock, volumenMl, pctFruta, chkConservantes.isSelected());
        }
        String tipoAgua = cbTipoAgua.getValue();
        if (tipoAgua == null) {
            throw new IllegalArgumentException("Selecciona el tipo de agua embotellada.");
        }
        return new AguaEmbotellada(codigo, nombre, precioBase, stock, volumenMl, tipoAgua, txtOrigen.getText());
    }

    private void actualizarCamposPorTipo() {
        String tipo = cbTipo.getValue();
        boolean esCarbonatada = BebidaCarbonatada.TIPO.equals(tipo);
        boolean esNatural = BebidaNatural.TIPO.equals(tipo);
        boolean esAgua = AguaEmbotellada.TIPO.equals(tipo);

        txtNivelGas.setDisable(!esCarbonatada);
        txtSabor.setDisable(!esCarbonatada);
        txtPorcentajeFruta.setDisable(!esNatural);
        chkConservantes.setDisable(!esNatural);
        cbTipoAgua.setDisable(!esAgua);
        txtOrigen.setDisable(!esAgua);
    }

    private void limpiarFormulario() {
        enEdicion = null;
        cbTipo.setDisable(false);
        cbTipo.setValue(null);
        txtCodigo.setDisable(false);
        txtCodigo.clear();
        txtNombre.clear();
        txtPrecioBase.clear();
        txtStock.clear();
        txtVolumenMl.clear();
        txtNivelGas.clear();
        txtSabor.clear();
        txtPorcentajeFruta.clear();
        chkConservantes.setSelected(false);
        cbTipoAgua.setValue(null);
        txtOrigen.clear();
        btnRegistrar.setText("Registrar");
        btnCancelar.setDisable(true);
        actualizarCamposPorTipo();
        tablaProductos.getSelectionModel().clearSelection();
    }

    private int leerEntero(String texto, String mensajeError) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    private double leerDecimal(String texto, String mensajeError) {
        try {
            double valor = Double.parseDouble(texto.trim().replace(',', '.'));
            if (!Double.isFinite(valor)) {
                throw new IllegalArgumentException(mensajeError);
            }
            return valor;
        } catch (Exception e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    private void mostrarExito(String mensaje) {
        mostrarMensaje(mensaje, "#eef5ec", "#a9cfa1", "#1e4620");
    }

    private void mostrarInfo(String mensaje) {
        mostrarMensaje(mensaje, "#eef3f8", "#a8c1d9", "#1f3a56");
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, "#fbeeee", "#e0a3a3", "#8a1f1f");
    }

    private void mostrarMensaje(String mensaje, String fondo, String borde, String texto) {
        lblMensaje.setStyle("-fx-padding: 6 10 6 10; -fx-background-color: " + fondo
                + "; -fx-border-color: " + borde + "; -fx-text-fill: " + texto + ";");
        lblMensaje.setText(mensaje);
    }
}

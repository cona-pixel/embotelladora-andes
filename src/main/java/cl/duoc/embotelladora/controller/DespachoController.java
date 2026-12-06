package cl.duoc.embotelladora.controller;

import cl.duoc.embotelladora.dao.PersistenciaException;
import cl.duoc.embotelladora.model.Cliente;
import cl.duoc.embotelladora.model.Despacho;
import cl.duoc.embotelladora.model.DetalleDespacho;
import cl.duoc.embotelladora.model.Producto;
import cl.duoc.embotelladora.repository.DespachoRepository;
import cl.duoc.embotelladora.repository.ProductoRepository;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.time.LocalDate;

public class DespachoController {

    private DespachoRepository despachoRepository;
    private ProductoRepository productoRepository;
    private boolean huboCambiosStock;

    private final ObservableList<DetalleDespacho> borrador = FXCollections.observableArrayList();
    private final ObservableList<Despacho> listaDespachos = FXCollections.observableArrayList();
    private final ObservableList<DetalleDespacho> detallesSeleccionado = FXCollections.observableArrayList();

    @FXML private TextField txtCliRut;
    @FXML private TextField txtCliNombre;
    @FXML private TextField txtCliDireccion;
    @FXML private TextField txtCliTelefono;

    @FXML private TextField txtNumeroDespacho;
    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private ComboBox<Producto> cbProducto;
    @FXML private TextField txtCantidad;

    @FXML private TableView<DetalleDespacho> tablaBorrador;
    @FXML private TableColumn<DetalleDespacho, String> colBorCodigo;
    @FXML private TableColumn<DetalleDespacho, String> colBorProducto;
    @FXML private TableColumn<DetalleDespacho, Integer> colBorCantidad;
    @FXML private TableColumn<DetalleDespacho, String> colBorSubtotal;

    @FXML private TableView<Despacho> tablaDespachos;
    @FXML private TableColumn<Despacho, String> colDesNumero;
    @FXML private TableColumn<Despacho, LocalDate> colDesFecha;
    @FXML private TableColumn<Despacho, String> colDesCliente;
    @FXML private TableColumn<Despacho, String> colDesEstado;
    @FXML private TableColumn<Despacho, Integer> colDesUnidades;
    @FXML private TableColumn<Despacho, String> colDesTotal;

    @FXML private Label lblTituloDetalle;
    @FXML private TableView<DetalleDespacho> tablaDetalle;
    @FXML private TableColumn<DetalleDespacho, String> colDetCodigo;
    @FXML private TableColumn<DetalleDespacho, String> colDetProducto;
    @FXML private TableColumn<DetalleDespacho, Integer> colDetCantidad;
    @FXML private TableColumn<DetalleDespacho, String> colDetPrecio;
    @FXML private TableColumn<DetalleDespacho, String> colDetSubtotal;

    @FXML private Label lblMensaje;

    @FXML
    private void initialize() {
        colBorCodigo.setCellValueFactory(new PropertyValueFactory<>("codigoProducto"));
        colBorProducto.setCellValueFactory(new PropertyValueFactory<>("nombreProducto"));
        colBorCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colBorSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotalFormateado"));
        tablaBorrador.setItems(borrador);
        tablaBorrador.setPlaceholder(new Label("Agrega productos al borrador."));

        colDesNumero.setCellValueFactory(new PropertyValueFactory<>("numeroDespacho"));
        colDesFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colDesCliente.setCellValueFactory(new PropertyValueFactory<>("nombreCliente"));
        colDesEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colDesUnidades.setCellValueFactory(new PropertyValueFactory<>("totalUnidades"));
        colDesTotal.setCellValueFactory(new PropertyValueFactory<>("totalFormateado"));
        tablaDespachos.setItems(listaDespachos);
        tablaDespachos.setPlaceholder(new Label("No hay despachos registrados."));

        tablaDespachos.getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> {
            mostrarDetalle(sel);
        });

        colDetCodigo.setCellValueFactory(new PropertyValueFactory<>("codigoProducto"));
        colDetProducto.setCellValueFactory(new PropertyValueFactory<>("nombreProducto"));
        colDetCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colDetPrecio.setCellValueFactory(new PropertyValueFactory<>("precioFormateado"));
        colDetSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotalFormateado"));
        tablaDetalle.setItems(detallesSeleccionado);
        tablaDetalle.setPlaceholder(new Label("Selecciona un despacho para ver su detalle."));
    }

    public void inicializarDatos(DespachoRepository despachoRepository, ProductoRepository productoRepository) {
        this.despachoRepository = despachoRepository;
        this.productoRepository = productoRepository;
        recargarDatos();
        sugerirNumeroDespacho();
    }

    public boolean isHuboCambiosStock() {
        return huboCambiosStock;
    }

    @FXML
    private void onGuardarCliente() {
        try {
            Cliente nuevo = new Cliente(
                    txtCliRut.getText(),
                    txtCliNombre.getText(),
                    txtCliDireccion.getText(),
                    txtCliTelefono.getText());
            despachoRepository.registrarCliente(nuevo);
            txtCliRut.clear();
            txtCliNombre.clear();
            txtCliDireccion.clear();
            txtCliTelefono.clear();
            recargarDatos();
            mostrarExito("Cliente " + nuevo.getNombre() + " registrado correctamente.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onAgregarItem() {
        Producto producto = cbProducto.getValue();
        if (producto == null) {
            mostrarError("Selecciona un producto para agregar al despacho.");
            return;
        }
        int cantidad;
        try {
            cantidad = Integer.parseInt(txtCantidad.getText().trim());
            if (cantidad <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }
        } catch (Exception e) {
            mostrarError("Cantidad: debe ser un numero entero mayor que cero.");
            return;
        }

        try {
            for (DetalleDespacho existente : borrador) {
                if (existente.getProducto().getCodigo().equalsIgnoreCase(producto.getCodigo())) {
                    long nuevaCantidad = (long) existente.getCantidad() + cantidad;
                    if (nuevaCantidad > Integer.MAX_VALUE) {
                        mostrarError("La cantidad acumulada excede el limite maximo permitido.");
                        return;
                    }
                    existente.setCantidad((int) nuevaCantidad);
                    tablaBorrador.refresh();
                    txtCantidad.clear();
                    mostrarInfo("Cantidad actualizada para " + producto.getCodigo() + " en el borrador.");
                    return;
                }
            }

            borrador.add(new DetalleDespacho(producto, cantidad));
            txtCantidad.clear();
            mostrarInfo("Producto " + producto.getCodigo() + " agregado al borrador.");
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onLimpiarBorrador() {
        borrador.clear();
        txtCantidad.clear();
        cbProducto.setValue(null);
        mostrarInfo("Borrador limpiado.");
    }

    @FXML
    private void onCrearDespacho() {
        Cliente cliente = cbCliente.getValue();
        if (cliente == null) {
            mostrarError("Selecciona un cliente para crear el despacho.");
            return;
        }
        if (borrador.isEmpty()) {
            mostrarError("Debes agregar al menos un producto al borrador.");
            return;
        }
        try {
            Despacho nuevo = new Despacho(txtNumeroDespacho.getText(), LocalDate.now(), cliente);
            for (DetalleDespacho d : borrador) {
                nuevo.agregarDetalle(d.getProducto(), d.getCantidad());
            }
            despachoRepository.registrarDespacho(nuevo);
            borrador.clear();
            recargarDatos();
            sugerirNumeroDespacho();
            mostrarExito("Despacho " + nuevo.getNumeroDespacho()
                    + " creado en estado PENDIENTE. Presiona 'Confirmar despacho' para descontar stock.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onConfirmarDespacho() {
        Despacho seleccionado = tablaDespachos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un despacho del historial para confirmar.");
            return;
        }
        try {
            despachoRepository.confirmarDespacho(seleccionado);
            huboCambiosStock = true;
            recargarDatos();
            mostrarExito("Despacho " + seleccionado.getNumeroDespacho()
                    + " confirmado. Stock descontado correctamente.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError("No se confirmo (no se desconto ningun stock): " + e.getMessage());
        }
    }

    @FXML
    private void onCancelarDespacho() {
        Despacho seleccionado = tablaDespachos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarError("Selecciona un despacho del historial para cancelar.");
            return;
        }
        try {
            despachoRepository.cancelarDespacho(seleccionado);
            recargarDatos();
            mostrarInfo("Despacho " + seleccionado.getNumeroDespacho() + " cancelado.");
        } catch (IllegalArgumentException | PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onVolver() {
        Stage stage = (Stage) tablaDespachos.getScene().getWindow();
        stage.close();
    }

    private void recargarDatos() {
        try {
            cbCliente.setItems(FXCollections.observableArrayList(despachoRepository.listarClientes()));
            cbProducto.setItems(FXCollections.observableArrayList(productoRepository.listarProductos()));
            listaDespachos.setAll(despachoRepository.listarDespachos());
            detallesSeleccionado.clear();
            lblTituloDetalle.setText("Detalle del despacho seleccionado");
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    private void mostrarDetalle(Despacho despacho) {
        if (despacho == null) {
            detallesSeleccionado.clear();
            lblTituloDetalle.setText("Detalle del despacho seleccionado");
            return;
        }
        detallesSeleccionado.setAll(despacho.getDetalles());
        lblTituloDetalle.setText("Detalle de " + despacho.getNumeroDespacho() + " — "
                + despacho.getCliente().getNombre() + " [" + despacho.getEstado() + "]");
    }

    private void sugerirNumeroDespacho() {
        int siguiente = listaDespachos.size() + 1;
        while (existeNumeroEnHistorial(String.format("DES-%03d", siguiente))) {
            siguiente++;
        }
        txtNumeroDespacho.setText(String.format("DES-%03d", siguiente));
    }

    private boolean existeNumeroEnHistorial(String numero) {
        for (Despacho d : listaDespachos) {
            if (d.getNumeroDespacho().equalsIgnoreCase(numero)) {
                return true;
            }
        }
        return false;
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
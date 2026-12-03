package cl.duoc.embotelladora.repository;

import cl.duoc.embotelladora.dao.DespachoDAO;
import cl.duoc.embotelladora.dao.PersistenciaException;
import cl.duoc.embotelladora.model.Cliente;
import cl.duoc.embotelladora.model.Despacho;
import cl.duoc.embotelladora.model.DetalleDespacho;
import cl.duoc.embotelladora.model.Producto;

import java.util.ArrayList;
import java.util.List;

public class DespachoRepository {
    private final DespachoDAO despachoDAO;
    private final ProductoRepository productoRepository;
    private final ArrayList<Despacho> despachos;

    public DespachoRepository(DespachoDAO despachoDAO, ProductoRepository productoRepository) {
        if (despachoDAO == null){
            throw new IllegalArgumentException("El DespachoDAO es obligatorio.");
        }
        if (productoRepository == null){
            throw new IllegalArgumentException("EL ProductoRepository es obligatorio.");
        }
        this.despachoDAO = despachoDAO;
        this.productoRepository = productoRepository;
        this.despachos = new ArrayList<>();
    }
    public List<Cliente> listarClientes() throws PersistenciaException{
        return despachoDAO.obtenerClientes();
    }
    public void registrarCliente(Cliente cliente) throws PersistenciaException{
        if (cliente == null){
            throw new IllegalArgumentException("El cliente no puede estar nulo.");
        }
        if (despachoDAO.buscarClientePorRut(cliente.getRut()) != null){
            throw new IllegalArgumentException("Ya existe un cliente registrado con el RUT. " + cliente.getRut() + ".");
        }
        despachoDAO.insertarCliente(cliente);
    }
    public List<Despacho> listarDespachos() throws PersistenciaException{
        List<Despacho> desdeBD = despachoDAO.obtenerDespachos();
        despachos.clear();
        despachos.addAll(desdeBD);
        return new ArrayList<>(despachos);
    }
    public void registrarDespacho(Despacho despacho) throws PersistenciaException{
        if (despacho == null){
            throw new IllegalArgumentException("El despacho no puede ser nulo");
        }
        if(despacho.getDetalles().isEmpty()){
            throw new IllegalArgumentException("Un despacho debe contener al menos un producto.");
        }
        if (despachoDAO.buscarDespachoPorNumero(despacho.getNumeroDespacho()) != null){
            throw new IllegalArgumentException("Ya existe un despacho con el numero. " + despacho.getNumeroDespacho() + ".");
        }
        despachoDAO.insertarDespacho(despacho);
        listarDespachos();
    }
    public void confirmarDespacho(Despacho despacho) throws PersistenciaException {
        if (despacho == null) {
            throw new IllegalArgumentException("Debe seleccionar un despacho para confirmar.");
        }

        for (DetalleDespacho det : despacho.getDetalles()) {
            Producto actualizado = productoRepository.buscarPorCodigo(det.getCodigoProducto());
            det.setProducto(actualizado);
        }

        despacho.confirmarDespacho();

        for (DetalleDespacho det : despacho.getDetalles()) {
            productoRepository.descontarStock(det.getCodigoProducto(), det.getCantidad());
        }
        despachoDAO.actualizarEstado(despacho.getNumeroDespacho(), despacho.getEstado());
        listarDespachos();
    }

    public void cancelarDespacho(Despacho despacho) throws PersistenciaException {
        if (despacho == null) {
            throw new IllegalArgumentException("Debe seleccionar un despacho para cancelar.");
        }
        despacho.cancelarDespacho();
        despachoDAO.actualizarEstado(despacho.getNumeroDespacho(), despacho.getEstado());
        listarDespachos();
    }

}

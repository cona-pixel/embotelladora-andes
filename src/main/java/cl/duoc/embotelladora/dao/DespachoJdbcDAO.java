package cl.duoc.embotelladora.dao;

import cl.duoc.embotelladora.conexion.ConexionBD;
import cl.duoc.embotelladora.model.Cliente;
import cl.duoc.embotelladora.model.Despacho;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import cl.duoc.embotelladora.model.AguaEmbotellada;
import cl.duoc.embotelladora.model.BebidaCarbonatada;
import cl.duoc.embotelladora.model.BebidaNatural;
import cl.duoc.embotelladora.model.DetalleDespacho;
import cl.duoc.embotelladora.model.Producto;
import java.sql.Date;
import java.sql.SQLIntegrityConstraintViolationException;
public class DespachoJdbcDAO implements DespachoDAO{
    private static final int TIPO_CARBONATADA = 1;
    private static final int TIPO_NATURAL = 2;
    private static final int TIPO_AGUA = 3;

    @Override
    public List<Cliente> obtenerClientes() throws PersistenciaException {
        String sql =  "SELECT rut, nombre, direccion, telefono FROM cliente ORDER BY nombre";
        List<Cliente> clientes = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                clientes.add(mapearCliente(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudieron cargar los clientes desde la base de datos.", e);
        }
        return clientes;
    }

    @Override
    public Cliente buscarClientePorRut(String rut) throws PersistenciaException {
        String sql = "SELECT rut, nombre, direccion, telefono FROM cliente WHERE rut = ?";

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, rut.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearCliente(rs);
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo buscar el cliente por RUT.", e);
        }
        return null;
    }

    @Override
    public void insertarCliente(Cliente cliente) throws PersistenciaException {
        String sql = "INSERT INTO cliente (rut, nombre, direccion, telefono) VALUES (?, ?, ?, ?)";

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, cliente.getRut());
            ps.setString(2, cliente.getNombre());
            ps.setString(3, cliente.getDireccion());
            ps.setString(4, cliente.getTelefono());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo registrar el cliente.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new PersistenciaException("Ya existe un cliente registrado con el RUT " + cliente.getRut() + ".", e);
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el cliente en la base de datos.", e);
        }
    }

    @Override
    public List<Despacho> obtenerDespachos() throws PersistenciaException {
        String sql = "SELECT d.numero_despacho, d.fecha, d.estado, "
                + "c.rut, c.nombre, c.direccion, c.telefono "
                + "FROM despacho d "
                + "INNER JOIN cliente c ON d.rut_cliente = c.rut "
                + "ORDER BY d.fecha DESC, d.numero_despacho DESC";
        List<Despacho> despachos = new ArrayList<>();

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String numero = rs.getString("numero_despacho");
                Cliente cliente = mapearCliente(rs);
                List<DetalleDespacho> detalles = cargarDetalles(con, numero);
                despachos.add(new Despacho(
                        numero,
                        rs.getDate("fecha").toLocalDate(),
                        cliente,
                        rs.getString("estado"),
                        detalles
                ));
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo cargar el historial de despachos.", e);
        }
        return despachos;
    }

    @Override
    public Despacho buscarDespachoPorNumero(String numeroDespacho) throws PersistenciaException {
        String sql = "SELECT d.numero_despacho, d.fecha, d.estado, "
                + "c.rut, c.nombre, c.direccion, c.telefono "
                + "FROM despacho d "
                + "INNER JOIN cliente c ON d.rut_cliente = c.rut "
                + "WHERE d.numero_despacho = ?";

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, numeroDespacho.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String numero = rs.getString("numero_despacho");
                    Cliente cliente = mapearCliente(rs);
                    List<DetalleDespacho> detalles = cargarDetalles(con, numero);
                    return new Despacho(
                            numero,
                            rs.getDate("fecha").toLocalDate(),
                            cliente,
                            rs.getString("estado"),
                            detalles
                    );
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo buscar el despacho " + numeroDespacho + ".", e);
        }
        return null;
    }

    @Override
    public void insertarDespacho(Despacho despacho) throws PersistenciaException {
        String sqlDespacho = "INSERT INTO despacho (numero_despacho, fecha, rut_cliente, estado) VALUES (?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_despacho (numero_despacho, codigo_producto, cantidad, precio_unitario) "
                + "VALUES (?, ?, ?, ?)";

        Connection con = null;
        try {
            con = ConexionBD.getConnection();
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(sqlDespacho)) {
                ps.setString(1, despacho.getNumeroDespacho());
                ps.setDate(2, Date.valueOf(despacho.getFecha()));
                ps.setString(3, despacho.getCliente().getRut());
                ps.setString(4, despacho.getEstado());

                if (ps.executeUpdate() == 0) {
                    throw new PersistenciaException("No se pudo registrar el despacho.");
                }
            }

            try (PreparedStatement psDet = con.prepareStatement(sqlDetalle)) {
                for (DetalleDespacho det : despacho.getDetalles()) {
                    psDet.setString(1, despacho.getNumeroDespacho());
                    psDet.setString(2, det.getProducto().getCodigo());
                    psDet.setInt(3, det.getCantidad());
                    psDet.setDouble(4, det.getPrecioUnitario());

                    if (psDet.executeUpdate() == 0) {
                        throw new PersistenciaException("No se pudo guardar el detalle del producto " + det.getCodigoProducto());
                    }
                }
            }

            con.commit();
        } catch (SQLIntegrityConstraintViolationException e) {
            revertir(con);
            throw new PersistenciaException("El numero de despacho " + despacho.getNumeroDespacho() + " ya existe.", e);
        } catch (SQLException e) {
            revertir(con);
            throw new PersistenciaException("No se pudo registrar el despacho en la base de datos.", e);
        } catch (PersistenciaException e) {
            revertir(con);
            throw e;
        } finally {
            restaurarAutoCommit(con);
            ConexionBD.cerrarConexion(con);
        }
    }

    @Override
    public void actualizarEstado(String numeroDespacho, String nuevoEstado) throws PersistenciaException {
        String sql = "UPDATE despacho SET estado = ? WHERE numero_despacho = ?";

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);
            ps.setString(2, numeroDespacho.trim().toUpperCase());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No se pudo actualizar el despacho: el registro no existe.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar el estado del despacho.", e);
        }
    }

    private List<DetalleDespacho> cargarDetalles(Connection con, String numeroDespacho) throws SQLException {
        String sql = "SELECT dd.cantidad, dd.precio_unitario AS precio_aplicado, "
                + "p.codigo, p.id_tipo, p.nombre, p.precio_unitario, p.stock, p.volumen_ml, "
                + "bc.nivel_gasificacion, bc.sabor, "
                + "bn.porcentaje_fruta, bn.contiene_conservantes, "
                + "ae.tipo_agua, ae.origen "
                + "FROM detalle_despacho dd "
                + "INNER JOIN producto p ON dd.codigo_producto = p.codigo "
                + "LEFT JOIN bebida_carbonatada bc ON p.codigo = bc.codigo_producto "
                + "LEFT JOIN bebida_natural bn ON p.codigo = bn.codigo_producto "
                + "LEFT JOIN agua_embotellada ae ON p.codigo = ae.codigo_producto "
                + "WHERE dd.numero_despacho = ? "
                + "ORDER BY dd.id_detalle";

        List<DetalleDespacho> detalles = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, numeroDespacho);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Producto prod = mapearProducto(rs);
                    detalles.add(new DetalleDespacho(prod, rs.getInt("cantidad"), rs.getDouble("precio_aplicado")));
                }
            }
        }
        return detalles;
    }

    private Cliente mapearCliente(ResultSet rs) throws SQLException {
        return new Cliente(
                rs.getString("rut"),
                rs.getString("nombre"),
                rs.getString("direccion"),
                rs.getString("telefono")
        );
    }

    private Producto mapearProducto(ResultSet rs) throws SQLException {
        int idTipo = rs.getInt("id_tipo");
        String codigo = rs.getString("codigo");
        String nombre = rs.getString("nombre");
        double precio = rs.getDouble("precio_unitario");
        int stock = rs.getInt("stock");
        int volumenML = rs.getInt("volumen_ml");

        if (idTipo == TIPO_CARBONATADA) {
            return new BebidaCarbonatada(codigo, nombre, precio, stock, volumenML,
                    rs.getDouble("nivel_gasificacion"), rs.getString("sabor"));
        } else if (idTipo == TIPO_NATURAL) {
            return new BebidaNatural(codigo, nombre, precio, stock, volumenML,
                    rs.getDouble("porcentaje_fruta"), rs.getBoolean("contiene_conservantes"));
        } else if (idTipo == TIPO_AGUA) {
            return new AguaEmbotellada(codigo, nombre, precio, stock, volumenML,
                    rs.getString("tipo_agua"), rs.getString("origen"));
        }
        throw new SQLException("Tipo de producto desconocido: " + idTipo);
    }

    private void revertir(Connection con) {
        if (con != null) {
            try { con.rollback(); } catch (SQLException ignored) {}
        }
    }

    private void restaurarAutoCommit(Connection con) {
        if (con != null) {
            try { con.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }


}

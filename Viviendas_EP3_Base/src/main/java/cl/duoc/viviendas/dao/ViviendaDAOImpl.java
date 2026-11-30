package cl.duoc.viviendas.dao;

import cl.duoc.viviendas.conexion.ConexionBD;
import cl.duoc.viviendas.model.Casa;
import cl.duoc.viviendas.model.Departamento;
import cl.duoc.viviendas.model.Vivienda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ViviendaDAOImpl implements ViviendaDAO {

    private static final int ID_TIPO_DEPARTAMENTO = 1;
    private static final int ID_TIPO_CASA = 2;

    private static final String SQL_SELECT_TODOS =
            "SELECT id, id_tipo, codigo, superficie, habitaciones, piso, "
                    + "gasto_comun_al_dia, estacionamiento, patio "
                    + "FROM vivienda ORDER BY id";

    private static final String SQL_INSERT =
            "INSERT INTO vivienda (id_tipo, codigo, superficie, habitaciones, piso, "
                    + "gasto_comun_al_dia, estacionamiento, patio) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE vivienda SET id_tipo = ?, codigo = ?, superficie = ?, habitaciones = ?, "
                    + "piso = ?, gasto_comun_al_dia = ?, estacionamiento = ?, patio = ? "
                    + "WHERE id = ?";

    private static final String SQL_DELETE = "DELETE FROM vivienda WHERE id = ?";

    @Override
    public List<Vivienda> obtenerTodos() throws PersistenciaException {
        List<Vivienda> viviendas = new ArrayList<>();

        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT_TODOS);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                viviendas.add(construirDesdeFila(rs));
            }
            return viviendas;

        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException("No fue posible leer las viviendas de la base de datos.", e);
        }
    }

    private Vivienda construirDesdeFila(ResultSet rs) throws SQLException {
        int idTipo = rs.getInt("id_tipo");
        String codigo = rs.getString("codigo");
        double superficie = rs.getDouble("superficie");
        int habitaciones = rs.getInt("habitaciones");

        Vivienda vivienda;
        if (idTipo == ID_TIPO_DEPARTAMENTO) {
            vivienda = new Departamento(
                    codigo,
                    superficie,
                    habitaciones,
                    rs.getInt("piso"),
                    rs.getBoolean("gasto_comun_al_dia"),
                    rs.getBoolean("estacionamiento"));
        } else if (idTipo == ID_TIPO_CASA) {
            vivienda = new Casa(codigo, superficie, habitaciones, rs.getBoolean("patio"));
        } else {
            throw new SQLException("Tipo de vivienda desconocido: " + idTipo);
        }
        vivienda.setId(rs.getInt("id"));
        return vivienda;
    }

    @Override
    public void insertar(Vivienda vivienda) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {

            asignarParametros(ps, vivienda);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar la vivienda en la base de datos.", e);
        }
    }

    @Override
    public void actualizar(Vivienda vivienda) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {

            asignarParametros(ps, vivienda);
            ps.setInt(9, vivienda.getId());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No fue posible actualizar la vivienda: el registro ya no existe.");
            }

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar la vivienda en la base de datos.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {

            ps.setInt(1, id);

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No fue posible eliminar la vivienda: el registro ya no existe.");
            }

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar la vivienda de la base de datos.", e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Vivienda vivienda) throws SQLException {
        ps.setString(2, vivienda.getCodigo());
        ps.setDouble(3, vivienda.getSuperficie());
        ps.setInt(4, vivienda.getHabitaciones());

        if (vivienda instanceof Departamento departamento) {
            ps.setInt(1, ID_TIPO_DEPARTAMENTO);
            ps.setInt(5, departamento.getPiso());
            ps.setInt(6, comoBit(departamento.isGastoComunAlDia()));
            ps.setInt(7, comoBit(departamento.isEstacionamiento()));
            ps.setNull(8, Types.INTEGER);
        } else if (vivienda instanceof Casa casa) {
            ps.setInt(1, ID_TIPO_CASA);
            ps.setNull(5, Types.INTEGER);
            ps.setNull(6, Types.INTEGER);
            ps.setNull(7, Types.INTEGER);
            ps.setInt(8, comoBit(casa.isPatio()));
        } else {
            throw new SQLException("Tipo de vivienda no soportado: " + vivienda.getTipo());
        }
    }

    private int comoBit(boolean valor) {
        return valor ? 1 : 0;
    }
}
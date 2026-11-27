package com.rutasur.repository;

import com.rutasur.model.Encomienda;
import com.rutasur.model.EncomiendaRastreoResponse;
import com.rutasur.model.EncomiendaRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class EncomiendaRepository {

    public static final RowMapper<Encomienda> BASE_MAPPER = (rs, rowNum) -> {
        Timestamp ts = rs.getTimestamp("fecha");
        return new Encomienda(
                rs.getInt("id"),
                rs.getString("codigo_seguimiento"),
                rs.getInt("remitente_id"),
                null,
                rs.getString("destinatario_nombre"),
                rs.getString("destinatario_dni"),
                rs.getString("descripcion_paquete"),
                rs.getString("ciudad_destino"),
                rs.getBigDecimal("costo_envio"),
                rs.getString("estado"),
                ts != null ? ts.toLocalDateTime() : null,
                rs.getString("agencia_origen")
        );
    };

    private static final RowMapper<Encomienda> WITH_REMITENTE_MAPPER = (rs, rowNum) -> {
        Timestamp ts = rs.getTimestamp("fecha");
        return new Encomienda(
                rs.getInt("id"),
                rs.getString("codigo_seguimiento"),
                rs.getInt("remitente_id"),
                rs.getString("remitente_nombre"),
                rs.getString("destinatario_nombre"),
                rs.getString("destinatario_dni"),
                rs.getString("descripcion_paquete"),
                rs.getString("ciudad_destino"),
                rs.getBigDecimal("costo_envio"),
                rs.getString("estado"),
                ts != null ? ts.toLocalDateTime() : null,
                rs.getString("agencia_origen")
        );
    };

    private static final RowMapper<EncomiendaRastreoResponse> RASTREO_MAPPER = (rs, rowNum) -> {
        Timestamp ts = rs.getTimestamp("fecha");
        return new EncomiendaRastreoResponse(
                rs.getInt("id"),
                rs.getString("codigo_seguimiento"),
                rs.getString("estado"),
                rs.getString("agencia_origen"),
                rs.getString("ciudad_destino"),
                rs.getString("descripcion_paquete"),
                ts != null ? ts.toLocalDateTime() : null
        );
    };

    private final JdbcTemplate jdbcTemplate;

    public EncomiendaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Encomienda insert(EncomiendaRequest req) {
        String sql = """
                INSERT INTO encomiendas (
                    remitente_id, destinatario_nombre, destinatario_dni,
                    descripcion_paquete, ciudad_destino, costo_envio, estado, agencia_origen
                )
                VALUES (?, ?, ?, ?, ?, ?, 'En origen', ?)
                RETURNING id, codigo_seguimiento, remitente_id, destinatario_nombre, destinatario_dni,
                          descripcion_paquete, ciudad_destino, costo_envio, estado, fecha, agencia_origen
                """;
        return jdbcTemplate.queryForObject(
                sql,
                BASE_MAPPER,
                req.remitenteId(),
                req.destinatarioNombre(),
                req.destinatarioDni(),
                req.descripcionPaquete(),
                req.ciudadDestino(),
                req.costoEnvio(),
                req.agenciaOrigen()
        );
    }

    public List<Encomienda> findAllWithRemitente() {
        String sql = """
                SELECT e.id, e.codigo_seguimiento, e.remitente_id, c.nombre AS remitente_nombre,
                       e.destinatario_nombre, e.destinatario_dni, e.descripcion_paquete,
                       e.ciudad_destino, e.costo_envio, e.estado, e.fecha, e.agencia_origen
                FROM encomiendas e
                INNER JOIN clientes_publico c ON e.remitente_id = c.id
                ORDER BY e.id DESC
                """;
        return jdbcTemplate.query(sql, WITH_REMITENTE_MAPPER);
    }

    public List<Encomienda> findFromSafeTableWithRemitente(String safeTableOrView) {
        String sql = "SELECT e.id, e.codigo_seguimiento, e.remitente_id, c.nombre AS remitente_nombre, "
                + "e.destinatario_nombre, e.destinatario_dni, e.descripcion_paquete, "
                + "e.ciudad_destino, e.costo_envio, e.estado, e.fecha, e.agencia_origen "
                + "FROM " + safeTableOrView + " e "
                + "INNER JOIN clientes_publico c ON e.remitente_id = c.id "
                + "ORDER BY e.id DESC";
        return jdbcTemplate.query(sql, WITH_REMITENTE_MAPPER);
    }

    public List<Encomienda> findByRemitenteId(Integer remitenteId) {
        String sql = """
                SELECT e.id, e.codigo_seguimiento, e.remitente_id, c.nombre AS remitente_nombre,
                       e.destinatario_nombre, e.destinatario_dni, e.descripcion_paquete,
                       e.ciudad_destino, e.costo_envio, e.estado, e.fecha, e.agencia_origen
                FROM encomiendas e
                INNER JOIN clientes_publico c ON e.remitente_id = c.id
                WHERE e.remitente_id = ?
                ORDER BY e.id DESC
                """;
        return jdbcTemplate.query(sql, WITH_REMITENTE_MAPPER, remitenteId);
    }

    public Optional<Encomienda> findById(Integer id) {
        String sql = """
                SELECT e.id, e.codigo_seguimiento, e.remitente_id, c.nombre AS remitente_nombre,
                       e.destinatario_nombre, e.destinatario_dni, e.descripcion_paquete,
                       e.ciudad_destino, e.costo_envio, e.estado, e.fecha, e.agencia_origen
                FROM encomiendas e
                INNER JOIN clientes_publico c ON e.remitente_id = c.id
                WHERE e.id = ?
                """;
        return jdbcTemplate.query(sql, WITH_REMITENTE_MAPPER, id).stream().findFirst();
    }

    public Optional<EncomiendaRastreoResponse> findRastreoByCodigo(String codigo) {
        String sql = """
                SELECT id, codigo_seguimiento, estado, agencia_origen, ciudad_destino, descripcion_paquete, fecha
                FROM encomiendas
                WHERE UPPER(codigo_seguimiento) = UPPER(?)
                """;
        return jdbcTemplate.query(sql, RASTREO_MAPPER, codigo).stream().findFirst();
    }

    public Optional<EncomiendaRastreoResponse> findRastreoById(Integer id) {
        String sql = """
                SELECT id, codigo_seguimiento, estado, agencia_origen, ciudad_destino, descripcion_paquete, fecha
                FROM encomiendas
                WHERE id = ?
                """;
        return jdbcTemplate.query(sql, RASTREO_MAPPER, id).stream().findFirst();
    }

    public int updateByIdAndAgencia(Integer id, String agenciaOrigen, String estado, BigDecimal costoEnvio) {
        String sql = "UPDATE encomiendas SET estado = ?, costo_envio = ? WHERE id = ? AND agencia_origen = ?";
        return jdbcTemplate.update(sql, estado, costoEnvio, id, agenciaOrigen);
    }

    public int deleteByIdAndAgencia(Integer id, String agenciaOrigen) {
        String sql = "DELETE FROM encomiendas WHERE id = ? AND agencia_origen = ?";
        return jdbcTemplate.update(sql, id, agenciaOrigen);
    }
}

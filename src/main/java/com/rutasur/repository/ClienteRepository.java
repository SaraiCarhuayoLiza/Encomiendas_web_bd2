package com.rutasur.repository;

import com.rutasur.model.AuthUserRecord;
import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClientePublico;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ClienteRepository {

    private static final RowMapper<ClientePublico> PUBLICO_MAPPER = (rs, rowNum) -> new ClientePublico(
            rs.getInt("id"),
            rs.getString("nombre"),
            rs.getString("ciudad")
    );

    private static final RowMapper<ClienteCompleto> COMPLETO_MAPPER = (rs, rowNum) -> new ClienteCompleto(
            rs.getInt("id"),
            rs.getString("nombre"),
            rs.getString("ciudad"),
            rs.getString("dni"),
            rs.getString("telefono"),
            rs.getString("email"),
            rs.getString("rol")
    );

    private static final RowMapper<AuthUserRecord> AUTH_MAPPER = (rs, rowNum) -> new AuthUserRecord(
            rs.getInt("id"),
            rs.getString("nombre"),
            rs.getString("ciudad"),
            rs.getString("dni"),
            rs.getString("telefono"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("rol")
    );

    private final JdbcTemplate jdbcTemplate;

    public ClienteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Integer insertPublico(String nombre, String ciudad) {
        String sql = "INSERT INTO clientes_publico (nombre, ciudad) VALUES (?, ?) RETURNING id";
        return jdbcTemplate.queryForObject(sql, Integer.class, nombre, ciudad);
    }

    public void insertSensible(
            Integer id,
            String dni,
            String telefono,
            String email,
            String passwordHash,
            String rol
    ) {
        String sql = """
                INSERT INTO clientes_sensible (id, dni, telefono, email, password_hash, rol)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(sql, id, dni, telefono, email, passwordHash, rol);
    }

    public List<ClientePublico> findAllPublico() {
        String sql = "SELECT id, nombre, ciudad FROM clientes_publico ORDER BY id ASC";
        return jdbcTemplate.query(sql, PUBLICO_MAPPER);
    }

    public List<ClienteCompleto> findAllCompleto() {
        String sql = "SELECT id, nombre, ciudad, dni, telefono, email, rol FROM clientes_completo ORDER BY id ASC";
        return jdbcTemplate.query(sql, COMPLETO_MAPPER);
    }

    public Optional<ClienteCompleto> findCompletoById(Integer id) {
        String sql = "SELECT id, nombre, ciudad, dni, telefono, email, rol FROM clientes_completo WHERE id = ?";
        return jdbcTemplate.query(sql, COMPLETO_MAPPER, id).stream().findFirst();
    }

    public Optional<AuthUserRecord> findAuthByEmail(String email) {
        String sql = """
                SELECT p.id, p.nombre, p.ciudad, s.dni, s.telefono, s.email, s.password_hash, s.rol
                FROM clientes_publico p
                INNER JOIN clientes_sensible s ON p.id = s.id
                WHERE LOWER(s.email) = LOWER(?)
                """;
        return jdbcTemplate.query(sql, AUTH_MAPPER, email).stream().findFirst();
    }

    public boolean existsPublicoById(Integer id) {
        String sql = "SELECT COUNT(*) FROM clientes_publico WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return count != null && count > 0;
    }

    public int updatePublico(Integer id, String nombre, String ciudad) {
        String sql = "UPDATE clientes_publico SET nombre = ?, ciudad = ? WHERE id = ?";
        return jdbcTemplate.update(sql, nombre, ciudad, id);
    }

    public int updateSensible(Integer id, String dni, String telefono, String email, String rol) {
        String sql = """
                UPDATE clientes_sensible
                SET dni = ?, telefono = ?, email = ?, rol = COALESCE(?, rol)
                WHERE id = ?
                """;
        return jdbcTemplate.update(sql, dni, telefono, email, rol, id);
    }

    public int deleteFromPublico(Integer id) {
        // ON DELETE CASCADE elimina automaticamente el registro asociado en clientes_sensible
        String sql = "DELETE FROM clientes_publico WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }
}

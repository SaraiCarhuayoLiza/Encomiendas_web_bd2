package com.rutasur.repository;

import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClientePublico;
import com.rutasur.model.ClienteSensible;
import com.rutasur.model.Encomienda;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AuditoriaRepository {

    public static final Map<String, String> NODOS_PERMITIDOS = Map.of(
            "ica", "encomiendas_ica",
            "lima", "encomiendas_lima",
            "arequipa", "encomiendas_arequipa",
            "cusco", "encomiendas_cusco",
            "trujillo", "encomiendas_trujillo",
            "piura", "encomiendas_piura",
            "reconstruida", "encomiendas_reconstruida"
    );

    private static final RowMapper<ClientePublico> CLIENTE_PUBLICO_MAPPER = (rs, rowNum) -> new ClientePublico(
            rs.getInt("id"),
            rs.getString("nombre"),
            rs.getString("ciudad")
    );

    private static final RowMapper<ClienteSensible> CLIENTE_SENSIBLE_MAPPER = (rs, rowNum) -> new ClienteSensible(
            rs.getInt("id"),
            rs.getString("dni"),
            rs.getString("telefono"),
            rs.getString("email"),
            rs.getString("rol")
    );

    private static final RowMapper<ClienteCompleto> CLIENTE_COMPLETO_MAPPER = (rs, rowNum) -> new ClienteCompleto(
            rs.getInt("id"),
            rs.getString("nombre"),
            rs.getString("ciudad"),
            rs.getString("dni"),
            rs.getString("telefono"),
            rs.getString("email"),
            rs.getString("rol")
    );

    private final JdbcTemplate jdbcTemplate;

    public AuditoriaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ClientePublico> findClientesPublico() {
        return jdbcTemplate.query(
                "SELECT id, nombre, ciudad FROM clientes_publico ORDER BY id ASC",
                CLIENTE_PUBLICO_MAPPER
        );
    }

    public List<ClienteSensible> findClientesSensible() {
        return jdbcTemplate.query(
                "SELECT id, dni, telefono, email, rol FROM clientes_sensible ORDER BY id ASC",
                CLIENTE_SENSIBLE_MAPPER
        );
    }

    public List<ClienteCompleto> findClientesCompleto() {
        return jdbcTemplate.query(
                "SELECT id, nombre, ciudad, dni, telefono, email, rol FROM clientes_completo ORDER BY id ASC",
                CLIENTE_COMPLETO_MAPPER
        );
    }

    public List<Encomienda> findEncomiendasByNodo(String nodoKey) {
        String tableName = resolveTableName(nodoKey);
        String sql = "SELECT id, codigo_seguimiento, remitente_id, destinatario_nombre, destinatario_dni, "
                + "descripcion_paquete, ciudad_destino, costo_envio, estado, fecha, agencia_origen "
                + "FROM " + tableName + " ORDER BY id ASC";
        return jdbcTemplate.query(sql, EncomiendaRepository.BASE_MAPPER);
    }

    public Map<String, Integer> countAllNodosHorizontales() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("ica", countTable("encomiendas_ica"));
        counts.put("lima", countTable("encomiendas_lima"));
        counts.put("arequipa", countTable("encomiendas_arequipa"));
        counts.put("cusco", countTable("encomiendas_cusco"));
        counts.put("trujillo", countTable("encomiendas_trujillo"));
        counts.put("piura", countTable("encomiendas_piura"));
        counts.put("reconstruida", countTable("encomiendas_reconstruida"));
        return counts;
    }

    public String resolveTableName(String nodoKey) {
        String normalized = nodoKey == null ? "" : nodoKey.trim().toLowerCase();
        String tableName = NODOS_PERMITIDOS.get(normalized);
        if (tableName == null) {
            throw new IllegalArgumentException(
                    "Nodo horizontal inválido: '" + nodoKey
                            + "'. Use: ica, lima, arequipa, cusco, trujillo, piura o reconstruida."
            );
        }
        return tableName;
    }

    private int countTable(String safeTableName) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + safeTableName, Integer.class);
        return count != null ? count : 0;
    }
}

package com.rutasur.service;

import com.rutasur.exception.BusinessValidationException;
import com.rutasur.exception.ResourceNotFoundException;
import com.rutasur.model.Encomienda;
import com.rutasur.model.EncomiendaRastreoResponse;
import com.rutasur.model.EncomiendaRequest;
import com.rutasur.model.EncomiendaUpdateRequest;
import com.rutasur.repository.ClienteRepository;
import com.rutasur.repository.EncomiendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class EncomiendaService {

    private static final Set<String> AGENCIAS_VALIDAS = Set.of(
            "Ica", "Lima", "Arequipa", "Cusco", "Trujillo", "Piura"
    );

    private static final Map<String, String> PARTICIONES_FISICAS = Map.of(
            "ica", "encomiendas_ica",
            "lima", "encomiendas_lima",
            "arequipa", "encomiendas_arequipa",
            "cusco", "encomiendas_cusco",
            "trujillo", "encomiendas_trujillo",
            "piura", "encomiendas_piura"
    );

    // Clave canonica ordenada alfabeticamente (ciudadA-ciudadB) para cubrir ida y vuelta
    private static final Map<String, Map<String, BigDecimal>> TARIFARIO = Map.ofEntries(
            Map.entry("Ica-Lima", tarifa("15.00", "24.00", "38.00", "55.00")),
            Map.entry("Arequipa-Ica", tarifa("18.00", "30.00", "46.00", "68.00")),
            Map.entry("Cusco-Ica", tarifa("20.00", "34.00", "50.00", "74.00")),
            Map.entry("Ica-Trujillo", tarifa("20.00", "34.00", "52.00", "76.00")),
            Map.entry("Ica-Piura", tarifa("22.00", "38.00", "58.00", "86.00")),
            Map.entry("Arequipa-Lima", tarifa("20.00", "35.00", "52.00", "78.00")),
            Map.entry("Cusco-Lima", tarifa("22.00", "36.00", "54.00", "80.00")),
            Map.entry("Lima-Trujillo", tarifa("18.00", "28.00", "44.00", "64.00")),
            Map.entry("Lima-Piura", tarifa("20.00", "34.00", "52.00", "76.00")),
            Map.entry("Arequipa-Cusco", tarifa("16.00", "26.00", "40.00", "58.00")),
            Map.entry("Arequipa-Trujillo", tarifa("24.00", "42.00", "64.00", "94.00")),
            Map.entry("Arequipa-Piura", tarifa("26.00", "46.00", "70.00", "102.00")),
            Map.entry("Cusco-Trujillo", tarifa("24.00", "44.00", "66.00", "96.00")),
            Map.entry("Cusco-Piura", tarifa("26.00", "48.00", "72.00", "105.00")),
            Map.entry("Piura-Trujillo", tarifa("16.00", "26.00", "40.00", "60.00"))
    );

    private final EncomiendaRepository encomiendaRepository;
    private final ClienteRepository clienteRepository;

    public EncomiendaService(EncomiendaRepository encomiendaRepository, ClienteRepository clienteRepository) {
        this.encomiendaRepository = encomiendaRepository;
        this.clienteRepository = clienteRepository;
    }

    private static Map<String, BigDecimal> tarifa(String sobre, String pequeno, String mediano, String grande) {
        return Map.of(
                "sobre", new BigDecimal(sobre),
                "pequeno", new BigDecimal(pequeno),
                "mediano", new BigDecimal(mediano),
                "grande", new BigDecimal(grande)
        );
    }

    private static String routeKey(String a, String b) {
        return a.compareTo(b) <= 0 ? (a + "-" + b) : (b + "-" + a);
    }

    public BigDecimal calcularTarifaOficial(String agenciaOrigen, String ciudadDestino, String tipoPaquete) {
        String origen = validarAgencia(agenciaOrigen);
        String destino = validarAgencia(ciudadDestino);
        String tipo = (tipoPaquete == null || tipoPaquete.isBlank()) ? "pequeno" : tipoPaquete.trim().toLowerCase();

        if (origen.equalsIgnoreCase(destino)) {
            return new BigDecimal("12.00");
        }

        Map<String, BigDecimal> ruta = TARIFARIO.get(routeKey(origen, destino));
        if (ruta == null) {
            throw new BusinessValidationException(
                    "Ruta no disponible en el tarifario. Selecciona una ciudad válida de RutaSur."
            );
        }

        BigDecimal monto = ruta.get(tipo);
        if (monto == null) {
            throw new BusinessValidationException(
                    "Tipo de paquete inválido. Usa: sobre, pequeno, mediano o grande."
            );
        }
        return monto;
    }

    @Transactional
    public Encomienda registrarEncomienda(EncomiendaRequest request, boolean calcularCostoEnServidor) {
        if (request.remitenteId() == null) {
            throw new BusinessValidationException("El remitente es obligatorio");
        }
        if (!clienteRepository.existsPublicoById(request.remitenteId())) {
            throw new BusinessValidationException(
                    "El cliente remitente con ID " + request.remitenteId() + " no existe"
            );
        }

        String agencia = validarAgencia(request.agenciaOrigen());
        String destino = request.ciudadDestino().trim();
        BigDecimal costoFinal = calcularCostoEnServidor || request.costoEnvio() == null
                ? calcularTarifaOficial(agencia, destino, request.tipoPaquete())
                : request.costoEnvio();

        EncomiendaRequest sanitized = new EncomiendaRequest(
                request.remitenteId(),
                request.destinatarioNombre().trim(),
                request.destinatarioDni().trim(),
                request.descripcionPaquete().trim(),
                destino,
                costoFinal,
                agencia,
                request.tipoPaquete()
        );

        Encomienda creada = encomiendaRepository.insert(sanitized);
        return encomiendaRepository.findById(creada.id()).orElse(creada);
    }

    public List<Encomienda> listarTodas() {
        return encomiendaRepository.findAllWithRemitente();
    }

    public List<Encomienda> listarPorNodoFisico(String agencia) {
        String key = agencia == null ? "" : agencia.trim().toLowerCase();
        String particion = PARTICIONES_FISICAS.get(key);
        if (particion == null) {
            throw new BusinessValidationException(
                    "Nodo inválido: '" + agencia + "'. Usa: Ica, Lima, Arequipa, Cusco, Trujillo o Piura."
            );
        }
        return encomiendaRepository.findFromSafeTableWithRemitente(particion);
    }

    public List<Encomienda> listarReconstruidaUnionAll() {
        return encomiendaRepository.findFromSafeTableWithRemitente("encomiendas_reconstruida");
    }

    public List<Encomienda> listarPorRemitente(Integer remitenteId) {
        return encomiendaRepository.findByRemitenteId(remitenteId);
    }

    public EncomiendaRastreoResponse rastrearPorCodigo(String codigo) {
        String limpio = codigo == null ? "" : codigo.trim();
        if (limpio.isEmpty()) {
            throw new BusinessValidationException("Ingresa un código de seguimiento o número de orden");
        }

        return encomiendaRepository.findRastreoByCodigo(limpio)
                .or(() -> {
                    if (limpio.matches("^[0-9]+$")) {
                        return encomiendaRepository.findRastreoById(Integer.valueOf(limpio));
                    }
                    return java.util.Optional.empty();
                })
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró ninguna encomienda con el código '" + limpio + "'"
                ));
    }

    @Transactional
    public Encomienda actualizarEncomienda(Integer id, EncomiendaUpdateRequest request) {
        String agencia = request.agenciaOrigen();
        if (agencia == null || agencia.isBlank()) {
            agencia = encomiendaRepository.findById(id)
                    .map(Encomienda::agenciaOrigen)
                    .orElseThrow(() -> new ResourceNotFoundException("No se encontró la encomienda con ID " + id));
        } else {
            agencia = validarAgencia(agencia);
        }

        int updated = encomiendaRepository.updateByIdAndAgencia(
                id,
                agencia,
                request.estado().trim(),
                request.costoEnvio()
        );

        if (updated == 0) {
            throw new ResourceNotFoundException(
                    "No se encontró la encomienda con ID " + id + " en la agencia " + agencia
            );
        }

        return encomiendaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la encomienda con ID " + id));
    }

    @Transactional
    public void eliminarEncomienda(Integer id, String agenciaOrigen) {
        String agencia = validarAgencia(agenciaOrigen);
        int deleted = encomiendaRepository.deleteByIdAndAgencia(id, agencia);
        if (deleted == 0) {
            throw new ResourceNotFoundException(
                    "No se encontró la encomienda con ID " + id + " en la agencia " + agencia
            );
        }
    }

    private String validarAgencia(String agenciaOrigen) {
        if (agenciaOrigen == null || !AGENCIAS_VALIDAS.contains(agenciaOrigen.trim())) {
            throw new BusinessValidationException(
                    "La ciudad/agencia debe ser Ica, Lima, Arequipa, Cusco, Trujillo o Piura"
            );
        }
        return agenciaOrigen.trim();
    }
}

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

    private static final Set<String> AGENCIAS_VALIDAS = Set.of("Ica", "Lima", "Arequipa");

    private static final Map<String, Map<String, BigDecimal>> TARIFARIO = Map.of(
            "Ica-Lima", Map.of(
                    "sobre", new BigDecimal("15.00"),
                    "pequeno", new BigDecimal("24.00"),
                    "mediano", new BigDecimal("38.00"),
                    "grande", new BigDecimal("55.00")
            ),
            "Lima-Ica", Map.of(
                    "sobre", new BigDecimal("15.00"),
                    "pequeno", new BigDecimal("24.00"),
                    "mediano", new BigDecimal("38.00"),
                    "grande", new BigDecimal("55.00")
            ),
            "Ica-Arequipa", Map.of(
                    "sobre", new BigDecimal("18.00"),
                    "pequeno", new BigDecimal("30.00"),
                    "mediano", new BigDecimal("46.00"),
                    "grande", new BigDecimal("68.00")
            ),
            "Arequipa-Ica", Map.of(
                    "sobre", new BigDecimal("18.00"),
                    "pequeno", new BigDecimal("30.00"),
                    "mediano", new BigDecimal("46.00"),
                    "grande", new BigDecimal("68.00")
            ),
            "Lima-Arequipa", Map.of(
                    "sobre", new BigDecimal("20.00"),
                    "pequeno", new BigDecimal("35.00"),
                    "mediano", new BigDecimal("52.00"),
                    "grande", new BigDecimal("78.00")
            ),
            "Arequipa-Lima", Map.of(
                    "sobre", new BigDecimal("20.00"),
                    "pequeno", new BigDecimal("35.00"),
                    "mediano", new BigDecimal("52.00"),
                    "grande", new BigDecimal("78.00")
            )
    );

    private final EncomiendaRepository encomiendaRepository;
    private final ClienteRepository clienteRepository;

    public EncomiendaService(EncomiendaRepository encomiendaRepository, ClienteRepository clienteRepository) {
        this.encomiendaRepository = encomiendaRepository;
        this.clienteRepository = clienteRepository;
    }

    public BigDecimal calcularTarifaOficial(String agenciaOrigen, String ciudadDestino, String tipoPaquete) {
        String origen = validarAgencia(agenciaOrigen);
        String destino = ciudadDestino == null ? "" : ciudadDestino.trim();
        String tipo = (tipoPaquete == null || tipoPaquete.isBlank()) ? "pequeno" : tipoPaquete.trim().toLowerCase();

        if (origen.equalsIgnoreCase(destino)) {
            return new BigDecimal("12.00");
        }

        Map<String, BigDecimal> ruta = TARIFARIO.get(origen + "-" + destino);
        if (ruta == null) {
            throw new BusinessValidationException(
                    "Ruta no disponible en el tarifario. Selecciona Ica, Lima o Arequipa como destino."
            );
        }

        BigDecimal tarifa = ruta.get(tipo);
        if (tarifa == null) {
            throw new BusinessValidationException(
                    "Tipo de paquete inválido. Usa: sobre, pequeno, mediano o grande."
            );
        }
        return tarifa;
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

    public List<Encomienda> listarPorRemitente(Integer remitenteId) {
        return encomiendaRepository.findByRemitenteId(remitenteId);
    }

    public EncomiendaRastreoResponse rastrearPorId(Integer id) {
        return encomiendaRepository.findRastreoById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró ninguna encomienda con el código #" + id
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
                    "La agencia de origen debe ser 'Ica', 'Lima' o 'Arequipa'"
            );
        }
        return agenciaOrigen.trim();
    }
}

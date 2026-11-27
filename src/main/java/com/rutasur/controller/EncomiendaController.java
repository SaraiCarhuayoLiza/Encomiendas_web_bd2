package com.rutasur.controller;

import com.rutasur.model.Encomienda;
import com.rutasur.model.EncomiendaRastreoResponse;
import com.rutasur.model.EncomiendaRequest;
import com.rutasur.model.EncomiendaUpdateRequest;
import com.rutasur.service.AuthService;
import com.rutasur.service.EncomiendaService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/encomiendas")
public class EncomiendaController {

    private final EncomiendaService encomiendaService;
    private final AuthService authService;

    public EncomiendaController(EncomiendaService encomiendaService, AuthService authService) {
        this.encomiendaService = encomiendaService;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<Encomienda> registrarEncomienda(
            @Valid @RequestBody EncomiendaRequest request,
            HttpSession session
    ) {
        String rol = authService.requireAuthenticatedRole(session);
        boolean esCliente = AuthService.ROLE_CLIENTE.equals(rol);
        Integer remitenteId = esCliente
                ? authService.requireClienteId(session)
                : request.remitenteId();

        EncomiendaRequest effectiveRequest = new EncomiendaRequest(
                remitenteId,
                request.destinatarioNombre(),
                request.destinatarioDni(),
                request.descripcionPaquete(),
                request.ciudadDestino(),
                esCliente ? null : request.costoEnvio(),
                request.agenciaOrigen(),
                request.tipoPaquete()
        );

        Encomienda creada = encomiendaService.registrarEncomienda(effectiveRequest, esCliente);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping("/mis-envios")
    public List<Encomienda> listarMisEnvios(HttpSession session) {
        Integer clienteId = authService.requireClienteId(session);
        return encomiendaService.listarPorRemitente(clienteId);
    }

    @GetMapping
    public List<Encomienda> listarTodas(HttpSession session) {
        authService.requireAdmin(session);
        return encomiendaService.listarTodas();
    }

    @GetMapping("/rastreo/{codigo}")
    public EncomiendaRastreoResponse rastrear(@PathVariable String codigo) {
        return encomiendaService.rastrearPorCodigo(codigo);
    }

    @PutMapping("/{id}")
    public Encomienda actualizarEncomienda(
            @PathVariable Integer id,
            @Valid @RequestBody EncomiendaUpdateRequest request,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        return encomiendaService.actualizarEncomienda(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> eliminarEncomienda(
            @PathVariable Integer id,
            @RequestParam("agenciaOrigen") String agenciaOrigen,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        encomiendaService.eliminarEncomienda(id, agenciaOrigen);
        return Map.of(
                "id", id,
                "agenciaOrigen", agenciaOrigen,
                "mensaje", "Encomienda eliminada de la partición correspondiente a " + agenciaOrigen
        );
    }
}

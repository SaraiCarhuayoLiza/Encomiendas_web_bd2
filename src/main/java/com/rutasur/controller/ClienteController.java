package com.rutasur.controller;

import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClientePublico;
import com.rutasur.model.ClienteRequest;
import com.rutasur.service.AuthService;
import com.rutasur.service.ClienteService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final AuthService authService;

    public ClienteController(ClienteService clienteService, AuthService authService) {
        this.clienteService = clienteService;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<ClienteCompleto> registrarCliente(
            @Valid @RequestBody ClienteRequest request,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        ClienteCompleto creado = clienteService.registrarCliente(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/publico")
    public List<ClientePublico> listarDirectorioPublico(HttpSession session) {
        authService.requireAdmin(session);
        return clienteService.listarDirectorioPublico();
    }

    @GetMapping
    public List<ClienteCompleto> listarClientesCompletos(HttpSession session) {
        authService.requireAdmin(session);
        return clienteService.listarClientesCompletos();
    }

    @GetMapping("/{id}")
    public ClienteCompleto obtenerPorId(@PathVariable Integer id, HttpSession session) {
        authService.requireAdmin(session);
        return clienteService.obtenerPorId(id);
    }

    @PutMapping("/{id}")
    public ClienteCompleto actualizarCliente(
            @PathVariable Integer id,
            @Valid @RequestBody ClienteRequest request,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        return clienteService.actualizarCliente(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> eliminarCliente(@PathVariable Integer id, HttpSession session) {
        authService.requireAdmin(session);
        clienteService.eliminarCliente(id);
        return Map.of(
                "id", id,
                "mensaje", "Cliente eliminado de clientes_publico (borrado en cascada aplicado en clientes_sensible)"
        );
    }
}

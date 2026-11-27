package com.rutasur.controller;

import com.rutasur.model.Encomienda;
import com.rutasur.service.AuthService;
import com.rutasur.service.EncomiendaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/encomiendas")
public class AdminEncomiendaController {

    private final EncomiendaService encomiendaService;
    private final AuthService authService;

    public AdminEncomiendaController(EncomiendaService encomiendaService, AuthService authService) {
        this.encomiendaService = encomiendaService;
        this.authService = authService;
    }

    @GetMapping("/nodo/{agencia}")
    public List<Encomienda> listarPorNodo(
            @PathVariable String agencia,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        return encomiendaService.listarPorNodoFisico(agencia);
    }

    @GetMapping("/reconstruida")
    public List<Encomienda> listarReconstruida(HttpSession session) {
        authService.requireAdmin(session);
        return encomiendaService.listarReconstruidaUnionAll();
    }
}

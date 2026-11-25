package com.rutasur.controller;

import com.rutasur.model.AuditoriaHorizontalResponse;
import com.rutasur.model.AuditoriaVerticalResponse;
import com.rutasur.service.AuditoriaService;
import com.rutasur.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;
    private final AuthService authService;

    public AuditoriaController(AuditoriaService auditoriaService, AuthService authService) {
        this.auditoriaService = auditoriaService;
        this.authService = authService;
    }

    @GetMapping("/vertical")
    public AuditoriaVerticalResponse auditoriaVertical(HttpSession session) {
        authService.requireAdmin(session);
        return auditoriaService.obtenerAuditoriaVertical();
    }

    @GetMapping("/horizontal")
    public AuditoriaHorizontalResponse auditoriaHorizontal(
            @RequestParam(name = "nodo", defaultValue = "reconstruida") String nodo,
            HttpSession session
    ) {
        authService.requireAdmin(session);
        return auditoriaService.obtenerAuditoriaHorizontal(nodo);
    }
}

package com.rutasur.controller;

import com.rutasur.model.AuthSessionResponse;
import com.rutasur.model.ClienteRequest;
import com.rutasur.model.LoginRequest;
import com.rutasur.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    public ResponseEntity<AuthSessionResponse> registrar(
            @Valid @RequestBody ClienteRequest request,
            HttpSession session
    ) {
        AuthSessionResponse sesion = authService.registrarCuentaCliente(request, session);
        return ResponseEntity.status(HttpStatus.CREATED).body(sesion);
    }

    @PostMapping("/login")
    public AuthSessionResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpSession session
    ) {
        return authService.login(request, session);
    }

    @GetMapping("/me")
    public AuthSessionResponse me(HttpSession session) {
        return authService.obtenerSesion(session);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession session) {
        authService.logout(session);
        return Map.of("mensaje", "Sesión cerrada correctamente");
    }
}

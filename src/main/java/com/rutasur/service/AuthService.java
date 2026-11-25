package com.rutasur.service;

import com.rutasur.config.PasswordHasher;
import com.rutasur.exception.BusinessValidationException;
import com.rutasur.exception.ForbiddenException;
import com.rutasur.exception.UnauthorizedException;
import com.rutasur.model.AuthSessionResponse;
import com.rutasur.model.AuthUserRecord;
import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClienteRequest;
import com.rutasur.model.LoginRequest;
import com.rutasur.repository.ClienteRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_CLIENTE = "CLIENTE";

    private static final String ATTR_ROLE = "RUTASUR_ROLE";
    private static final String ATTR_CLIENTE_ID = "RUTASUR_CLIENTE_ID";
    private static final String ATTR_NOMBRE = "RUTASUR_NOMBRE";
    private static final String ATTR_CIUDAD = "RUTASUR_CIUDAD";
    private static final String ATTR_EMAIL = "RUTASUR_EMAIL";

    private final ClienteService clienteService;
    private final ClienteRepository clienteRepository;
    private final PasswordHasher passwordHasher;

    public AuthService(
            ClienteService clienteService,
            ClienteRepository clienteRepository,
            PasswordHasher passwordHasher
    ) {
        this.clienteService = clienteService;
        this.clienteRepository = clienteRepository;
        this.passwordHasher = passwordHasher;
    }

    public AuthSessionResponse registrarCuentaCliente(ClienteRequest request, HttpSession session) {
        if (request.password() == null || request.password().trim().length() < 6) {
            throw new BusinessValidationException("La contraseña debe tener al menos 6 caracteres.");
        }

        // Todos los registros desde el formulario publico se crean con rol CLIENTE en la BD
        String passwordHash = passwordHasher.hash(request.password().trim());
        ClienteCompleto creado = clienteService.registrarConCuenta(request, passwordHash, ROLE_CLIENTE);

        guardarSesion(session, creado.id(), creado.nombre(), creado.ciudad(), creado.email(), creado.rol());
        return obtenerSesion(session);
    }

    public AuthSessionResponse login(LoginRequest request, HttpSession session) {
        String email = request.email().trim();
        String password = request.password().trim();

        AuthUserRecord usuario = clienteRepository.findAuthByEmail(email)
                .orElseThrow(() -> new UnauthorizedException(
                        "Credenciales incorrectas. Verifica tu correo electrónico y contraseña."
                ));

        boolean valido;
        if (usuario.passwordHash() != null && !usuario.passwordHash().isBlank()) {
            valido = passwordHasher.matches(password, usuario.passwordHash());
        } else {
            // Compatibilidad con registros semilla antiguos que aun no tienen password_hash
            valido = usuario.dni() != null && usuario.dni().trim().equals(password);
        }

        if (!valido) {
            throw new UnauthorizedException(
                    "Credenciales incorrectas. Verifica tu correo electrónico y contraseña."
            );
        }

        String rolBD = (usuario.rol() == null || usuario.rol().isBlank()) ? ROLE_CLIENTE : usuario.rol().trim();
        guardarSesion(session, usuario.id(), usuario.nombre(), usuario.ciudad(), usuario.email(), rolBD);
        return obtenerSesion(session);
    }

    public AuthSessionResponse obtenerSesion(HttpSession session) {
        if (session == null) {
            return AuthSessionResponse.anonimo();
        }
        String rol = (String) session.getAttribute(ATTR_ROLE);
        if (rol == null) {
            return AuthSessionResponse.anonimo();
        }
        return new AuthSessionResponse(
                true,
                rol,
                (Integer) session.getAttribute(ATTR_CLIENTE_ID),
                (String) session.getAttribute(ATTR_NOMBRE),
                (String) session.getAttribute(ATTR_CIUDAD),
                (String) session.getAttribute(ATTR_EMAIL)
        );
    }

    public void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }

    public void requireAdmin(HttpSession session) {
        String rol = requireRole(session);
        if (!ROLE_ADMIN.equals(rol)) {
            throw new ForbiddenException("Esta acción es exclusiva del Administrador.");
        }
    }

    public String requireAuthenticatedRole(HttpSession session) {
        return requireRole(session);
    }

    public Integer requireClienteId(HttpSession session) {
        String rol = requireRole(session);
        if (!ROLE_CLIENTE.equals(rol)) {
            throw new ForbiddenException("Esta consulta corresponde a una cuenta de Cliente.");
        }
        Integer clienteId = (Integer) session.getAttribute(ATTR_CLIENTE_ID);
        if (clienteId == null) {
            throw new UnauthorizedException("Sesión inválida. Vuelve a iniciar sesión.");
        }
        return clienteId;
    }

    private String requireRole(HttpSession session) {
        if (session == null) {
            throw new UnauthorizedException("Debes iniciar sesión para continuar.");
        }
        String rol = (String) session.getAttribute(ATTR_ROLE);
        if (rol == null) {
            throw new UnauthorizedException("Debes iniciar sesión para continuar.");
        }
        return rol;
    }

    private void guardarSesion(
            HttpSession session,
            Integer id,
            String nombre,
            String ciudad,
            String email,
            String rol
    ) {
        session.setAttribute(ATTR_ROLE, rol);
        session.setAttribute(ATTR_CLIENTE_ID, id);
        session.setAttribute(ATTR_NOMBRE, nombre);
        session.setAttribute(ATTR_CIUDAD, ciudad);
        session.setAttribute(ATTR_EMAIL, email);
    }
}

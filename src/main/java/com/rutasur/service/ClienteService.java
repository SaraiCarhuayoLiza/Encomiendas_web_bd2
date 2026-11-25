package com.rutasur.service;

import com.rutasur.config.PasswordHasher;
import com.rutasur.exception.ResourceNotFoundException;
import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClientePublico;
import com.rutasur.model.ClienteRequest;
import com.rutasur.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PasswordHasher passwordHasher;

    public ClienteService(ClienteRepository clienteRepository, PasswordHasher passwordHasher) {
        this.clienteRepository = clienteRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional
    public ClienteCompleto registrarCliente(ClienteRequest request) {
        String rol = (request.rol() == null || request.rol().isBlank()) ? "CLIENTE" : request.rol().trim();
        String passwordHash = (request.password() != null && !request.password().isBlank())
                ? passwordHasher.hash(request.password())
                : null;
        return registrarConCuenta(request, passwordHash, rol);
    }

    @Transactional
    public ClienteCompleto registrarConCuenta(ClienteRequest request, String passwordHash, String rol) {
        String nombre = request.nombre().trim();
        String ciudad = request.ciudad().trim();
        String dni = request.dni().trim();
        String telefono = request.telefono().trim();
        String email = request.email().trim().toLowerCase();
        String rolFinal = (rol == null || rol.isBlank()) ? "CLIENTE" : rol.trim();

        Integer nuevoId = clienteRepository.insertPublico(nombre, ciudad);
        clienteRepository.insertSensible(nuevoId, dni, telefono, email, passwordHash, rolFinal);

        return new ClienteCompleto(nuevoId, nombre, ciudad, dni, telefono, email, rolFinal);
    }

    public List<ClientePublico> listarDirectorioPublico() {
        return clienteRepository.findAllPublico();
    }

    public List<ClienteCompleto> listarClientesCompletos() {
        return clienteRepository.findAllCompleto();
    }

    public ClienteCompleto obtenerPorId(Integer id) {
        return clienteRepository.findCompletoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el cliente con ID " + id));
    }

    @Transactional
    public ClienteCompleto actualizarCliente(Integer id, ClienteRequest request) {
        if (!clienteRepository.existsPublicoById(id)) {
            throw new ResourceNotFoundException("No se encontró el cliente con ID " + id);
        }

        String nombre = request.nombre().trim();
        String ciudad = request.ciudad().trim();
        String dni = request.dni().trim();
        String telefono = request.telefono().trim();
        String email = request.email().trim().toLowerCase();
        String rol = (request.rol() == null || request.rol().isBlank()) ? null : request.rol().trim();

        clienteRepository.updatePublico(id, nombre, ciudad);
        int updatedSensible = clienteRepository.updateSensible(id, dni, telefono, email, rol);
        if (updatedSensible == 0) {
            clienteRepository.insertSensible(id, dni, telefono, email, null, rol != null ? rol : "CLIENTE");
        }

        return clienteRepository.findCompletoById(id)
                .orElse(new ClienteCompleto(id, nombre, ciudad, dni, telefono, email, rol != null ? rol : "CLIENTE"));
    }

    @Transactional
    public void eliminarCliente(Integer id) {
        int deleted = clienteRepository.deleteFromPublico(id);
        if (deleted == 0) {
            throw new ResourceNotFoundException("No se encontró el cliente con ID " + id);
        }
    }
}

package com.rutasur.service;

import com.rutasur.model.AuditoriaHorizontalResponse;
import com.rutasur.model.AuditoriaVerticalResponse;
import com.rutasur.model.ClienteCompleto;
import com.rutasur.model.ClientePublico;
import com.rutasur.model.ClienteSensible;
import com.rutasur.model.Encomienda;
import com.rutasur.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(AuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    public AuditoriaVerticalResponse obtenerAuditoriaVertical() {
        List<ClientePublico> publico = auditoriaRepository.findClientesPublico();
        List<ClienteSensible> sensible = auditoriaRepository.findClientesSensible();
        List<ClienteCompleto> completo = auditoriaRepository.findClientesCompleto();

        Map<String, Integer> conteos = new LinkedHashMap<>();
        conteos.put("clientes_publico", publico.size());
        conteos.put("clientes_sensible", sensible.size());
        conteos.put("clientes_completo", completo.size());

        return new AuditoriaVerticalResponse(publico, sensible, completo, conteos);
    }

    public AuditoriaHorizontalResponse obtenerAuditoriaHorizontal(String nodo) {
        String clave = (nodo == null || nodo.isBlank()) ? "reconstruida" : nodo.trim().toLowerCase();
        String tablaConsultada = auditoriaRepository.resolveTableName(clave);
        List<Encomienda> registros = auditoriaRepository.findEncomiendasByNodo(clave);
        Map<String, Integer> conteosPorNodo = auditoriaRepository.countAllNodosHorizontales();

        return new AuditoriaHorizontalResponse(
                clave,
                tablaConsultada,
                registros.size(),
                registros,
                conteosPorNodo
        );
    }
}

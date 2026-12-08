package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.ResultadoPaginado;
import com.resimanager.backoffice.domain.model.enums.Estatus;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import com.resimanager.backoffice.infrastructure.persistence.repository.PropietarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaPropietarioAdapter implements PropietarioRepositoryPort {

    private final PropietarioRepository repository;

    @Override
    public Optional<Propietario> buscarPorId(Integer id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Propietario> buscarPorPropiedadYPersona(Integer propiedadId, Integer personaId) {
        return repository.findByPropiedadIdAndPerId(propiedadId, personaId);
    }

    @Override
    public List<Propietario> listarPorPropiedad(Integer propiedadId) {
        return repository.findByPropiedadIdAndSts(propiedadId, "A");
    }

    @Override
    public List<Propietario> listarPorPersona(Integer personaId) {
        return repository.findByPerIdAndSts(personaId, "A");
    }

    @Override
    public ResultadoPaginado<Propietario> buscarConFiltros(Estatus estatus, Integer conjuntoId,
                                                           String busqueda, int pagina, int limite) {
        PageRequest pageable = PageRequest.of(pagina - 1, limite);
        Page<Propietario> result = repository.findAllWithFilters(
                estatus != null ? estatus.codigo() : null, conjuntoId, busqueda, pageable);
        return new ResultadoPaginado<>(result.getContent(), result.getTotalElements(), pagina, limite);
    }

    @Override
    public Propietario guardar(Propietario propietario) {
        return repository.save(propietario);
    }

    @Override
    public void eliminar(Integer id) {
        repository.deleteById(id);
    }

    @Override
    public long contarActivas() {
        return repository.countBySts("A");
    }
}

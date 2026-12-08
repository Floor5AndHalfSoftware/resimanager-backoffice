package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.infrastructure.persistence.repository.PropietarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(JpaPropietarioAdapter.class)
class JpaPropietarioAdapterTest {

    @Autowired
    private JpaPropietarioAdapter adapter;

    @Autowired
    private PropietarioRepository repository;

    private Propietario relacion(Integer conjId, Integer perId, Integer propiedadId, String pct) {
        Propietario p = new Propietario();
        p.setConjId(conjId);
        p.setPerId(perId);
        p.setPropiedadId(propiedadId);
        p.setPct(new BigDecimal(pct));
        p.setFchDesde(LocalDate.now());
        p.setSts("A");
        p.setFchHorCrea(OffsetDateTime.now());
        p.setEstCrea("TEST");
        p.setFchHorMod(OffsetDateTime.now());
        p.setEstMod("TEST");
        return p;
    }

    @Test
    void permiteCopropiedadYMúltiplesUnidades() {
        adapter.guardar(relacion(1, 100, 10, "50.00"));
        adapter.guardar(relacion(1, 200, 10, "50.00"));
        adapter.guardar(relacion(1, 100, 20, "100.00"));

        assertThat(repository.findAll()).hasSize(3);
        assertThat(adapter.listarPorPropiedad(10)).hasSize(2);
        assertThat(adapter.buscarPorPropiedadYPersona(20, 100)).isPresent();
    }
}

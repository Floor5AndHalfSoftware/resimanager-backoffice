package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.infrastructure.persistence.repository.PropiedadRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(JpaZonaAdapter.class)
class JpaZonaAdapterTest {

    @Autowired
    private JpaZonaAdapter adapter;

    @Autowired
    private PropiedadRepository propiedadRepository;

    private Zona nuevaZona() {
        Zona zona = new Zona();
        zona.setConjId(1);
        zona.setTipo(TipoZona.EDIFICIO);
        zona.setNombre("Torre A");
        zona.setPisos(10);
        zona.setUnidadesPorPiso(4);
        zona.setOrden(0);
        zona.setSts("A");
        zona.setUsrCrea(1);
        zona.setFchHorCrea(OffsetDateTime.now());
        zona.setEstCrea("TEST");
        zona.setUsrMod(1);
        zona.setFchHorMod(OffsetDateTime.now());
        zona.setEstMod("TEST");
        return zona;
    }

    @Test
    void persisteYRecuperaZonaYAtributosDeUnidad() {
        Zona guardada = adapter.guardar(nuevaZona());
        assertThat(guardada.getId()).isNotNull();

        Optional<Zona> recuperada = adapter.buscarPorId(guardada.getId());
        assertThat(recuperada).isPresent();
        assertThat(recuperada.get().getPisos()).isEqualTo(10);

        Propiedad propiedad = new Propiedad();
        propiedad.setPpConjId(1);
        propiedad.setPpCdpId(2);
        propiedad.setPpZonId(guardada.getId());
        propiedad.setPpTipoUnidad(TipoUnidad.APARTAMENTO);
        propiedad.setPpNumero("A-501");
        propiedad.setPpAreaM2(new BigDecimal("80.00"));
        propiedad.setPpCantidad(new BigDecimal("80.00"));
        propiedad.setPpHabitaciones(3);
        propiedad.setPpPiso(5);
        propiedad.setPpCoefParticipacion(new BigDecimal("0.01000000"));
        propiedad.setPpSts("A");
        propiedad.setPpUsrCrea(1);
        propiedad.setPpFchHorCrea(OffsetDateTime.now());
        propiedad.setPpEstCrea("TEST");
        propiedad.setPpUsrMod(1);
        propiedad.setPpFchHorMod(OffsetDateTime.now());
        propiedad.setPpEstMod("TEST");
        Propiedad propGuardada = propiedadRepository.save(propiedad);

        Propiedad propRecuperada = propiedadRepository.findById(propGuardada.getPpid()).orElseThrow();
        assertThat(propRecuperada.getPpPiso()).isEqualTo(5);
        assertThat(propRecuperada.getPpAreaM2()).isEqualByComparingTo("80.00");
        assertThat(propRecuperada.getPpHabitaciones()).isEqualTo(3);
    }
}

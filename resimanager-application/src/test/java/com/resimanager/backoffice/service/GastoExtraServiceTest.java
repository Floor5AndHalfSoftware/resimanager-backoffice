package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
import com.resimanager.backoffice.domain.port.out.AdjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FileStoragePort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GastoExtraServiceTest {

    private final GastoExtraRepositoryPort gastoPort = mock(GastoExtraRepositoryPort.class);
    private final GastoProrrateoRepositoryPort prorrateoPort = mock(GastoProrrateoRepositoryPort.class);
    private final AdjuntoRepositoryPort adjuntoPort = mock(AdjuntoRepositoryPort.class);
    private final PropiedadRepositoryPort propiedadPort = mock(PropiedadRepositoryPort.class);
    private final MonedaRepositoryPort monedaPort = mock(MonedaRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final FileStoragePort storagePort = mock(FileStoragePort.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    private final GastoExtraService service = new GastoExtraService(gastoPort, prorrateoPort, adjuntoPort,
            propiedadPort, monedaPort, personaPort, storagePort, new ProrrateoService(), auditoria);

    @BeforeEach
    void setUp() {
        Moneda moneda = new Moneda();
        moneda.setId(2);
        when(monedaPort.buscarPorId(2)).thenReturn(Optional.of(moneda));
        Persona persona = new Persona();
        persona.setId(1);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(persona));
        when(gastoPort.guardar(any())).thenAnswer(inv -> {
            GastoExtra g = inv.getArgument(0);
            if (g.getId() == null) g.setId(1);
            return g;
        });
        when(prorrateoPort.guardar(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private GastoExtra gasto(EstadoGasto estado) {
        GastoExtra g = new GastoExtra();
        g.setId(1);
        g.setConjId(1);
        g.setDescripcion("Bomba de agua");
        g.setMontoTotal(new BigDecimal("1000.00"));
        g.setMonedaId(2);
        g.setEstado(estado);
        return g;
    }

    @Test
    void aprobarExigeLosTresSoportes() {
        when(gastoPort.buscarPorId(1)).thenReturn(Optional.of(gasto(EstadoGasto.BORRADOR)));
        when(adjuntoPort.listarPorGasto(1)).thenReturn(List.of(adjunto(TipoAdjunto.DANO)));

        assertThatThrownBy(() -> service.aprobar(1, "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("soportes");
    }

    @Test
    void apruebaConSoportesCompletos() {
        when(gastoPort.buscarPorId(1)).thenReturn(Optional.of(gasto(EstadoGasto.BORRADOR)));
        when(adjuntoPort.listarPorGasto(1)).thenReturn(List.of(
                adjunto(TipoAdjunto.DANO), adjunto(TipoAdjunto.FACTURA), adjunto(TipoAdjunto.PRESUPUESTO)));

        GastoExtra resultado = service.aprobar(1, "admin", "TEST");

        assertThat(resultado.getEstado()).isEqualTo(EstadoGasto.APROBADO);
    }

    @Test
    void aplicarProrrateaEntreUnidades() {
        when(gastoPort.buscarPorId(1)).thenReturn(Optional.of(gasto(EstadoGasto.APROBADO)));
        when(propiedadPort.listarActivasPorConjunto(1)).thenReturn(List.of(
                unidad(10, "0.5"), unidad(20, "0.3"), unidad(30, "0.2")));

        List<GastoProrrateo> prorrateos = service.aplicar(1, "2026-12", "admin", "TEST");

        assertThat(prorrateos).hasSize(3);
        BigDecimal suma = prorrateos.stream().map(GastoProrrateo::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(suma).isEqualByComparingTo("1000.00");
    }

    @Test
    void noAplicarSiNoEstaAprobado() {
        when(gastoPort.buscarPorId(1)).thenReturn(Optional.of(gasto(EstadoGasto.BORRADOR)));

        assertThatThrownBy(() -> service.aplicar(1, "2026-12", "admin", "TEST"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("APROBADO");
    }

    private Adjunto adjunto(TipoAdjunto tipo) {
        Adjunto a = new Adjunto();
        a.setTipo(tipo);
        return a;
    }

    private Propiedad unidad(int id, String coef) {
        Propiedad p = new Propiedad();
        p.setPpid(id);
        p.setPpCoefParticipacion(new BigDecimal(coef));
        return p;
    }
}

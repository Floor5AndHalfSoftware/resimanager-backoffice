package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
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
@Import({JpaGastoExtraAdapter.class, JpaGastoProrrateoAdapter.class, JpaAdjuntoAdapter.class})
class JpaGastoExtraAdapterTest {

    @Autowired
    private JpaGastoExtraAdapter gastoAdapter;

    @Autowired
    private JpaGastoProrrateoAdapter prorrateoAdapter;

    @Autowired
    private JpaAdjuntoAdapter adjuntoAdapter;

    private GastoExtra gasto() {
        GastoExtra g = new GastoExtra();
        g.setConjId(1);
        g.setZonId(3);
        g.setDescripcion("Reparación bomba");
        g.setMontoTotal(new BigDecimal("1000.00"));
        g.setMonedaId(2);
        g.setFecha(LocalDate.now());
        g.setEstado(EstadoGasto.BORRADOR);
        g.setUsrCrea(1);
        g.setFchHorCrea(OffsetDateTime.now());
        g.setEstCrea("TEST");
        g.setUsrMod(1);
        g.setFchHorMod(OffsetDateTime.now());
        g.setEstMod("TEST");
        return g;
    }

    @Test
    void persisteGastoProrrateoYAdjunto() {
        GastoExtra guardado = gastoAdapter.guardar(gasto());

        GastoProrrateo prorrateo = new GastoProrrateo();
        prorrateo.setGastoId(guardado.getId());
        prorrateo.setPropiedadId(10);
        prorrateo.setMonto(new BigDecimal("250.00"));
        prorrateoAdapter.guardar(prorrateo);

        Adjunto adjunto = new Adjunto();
        adjunto.setGastoId(guardado.getId());
        adjunto.setTipo(TipoAdjunto.FACTURA);
        adjunto.setNombre("factura.pdf");
        adjunto.setMime("application/pdf");
        adjunto.setSize(123L);
        adjunto.setSha256("a".repeat(64));
        adjunto.setRuta("gastos/factura.pdf");
        adjunto.setFchHorCrea(OffsetDateTime.now());
        adjuntoAdapter.guardar(adjunto);

        assertThat(gastoAdapter.buscarPorId(guardado.getId())).isPresent();
        assertThat(prorrateoAdapter.listarPorGasto(guardado.getId())).hasSize(1);
        assertThat(adjuntoAdapter.listarPorGasto(guardado.getId())).hasSize(1);
    }
}

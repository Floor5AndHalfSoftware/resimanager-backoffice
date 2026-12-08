package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturaLinea;
import com.resimanager.backoffice.domain.model.enums.ConceptoLinea;
import com.resimanager.backoffice.domain.model.enums.EstadoFactura;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({JpaFacturaAdapter.class, JpaFacturaLineaAdapter.class})
class JpaFacturaAdapterTest {

    @Autowired
    private JpaFacturaAdapter facturaAdapter;

    @Autowired
    private JpaFacturaLineaAdapter lineaAdapter;

    private Factura factura() {
        Factura f = new Factura();
        f.setPropiedadId(10);
        f.setConjId(1);
        f.setPeriodo("2026-12");
        f.setMonedaId(2);
        f.setTasaAplicada(BigDecimal.ONE);
        f.setSubtotal(new BigDecimal("291.00"));
        f.setTotal(new BigDecimal("291.00"));
        f.setEstado(EstadoFactura.EMITIDA);
        f.setFchEmision(OffsetDateTime.now());
        f.setUsrCrea(1);
        f.setEstCrea("TEST");
        f.setUsrMod(1);
        f.setFchHorMod(OffsetDateTime.now());
        f.setEstMod("TEST");
        return f;
    }

    @Test
    void persisteFacturaYLineas() {
        Factura guardada = facturaAdapter.guardar(factura());

        FacturaLinea linea = new FacturaLinea();
        linea.setFacturaId(guardada.getId());
        linea.setConcepto(ConceptoLinea.BASE);
        linea.setDescripcion("Cuota base");
        linea.setMonto(new BigDecimal("100.00"));
        lineaAdapter.guardar(linea);

        assertThat(facturaAdapter.buscarActivaPorPropiedadYPeriodo(10, "2026-12")).isPresent();
        assertThat(lineaAdapter.listarPorFactura(guardada.getId())).hasSize(1);
        assertThat(lineaAdapter.listarPorFactura(guardada.getId()).get(0).getMonto())
                .isEqualByComparingTo("100.00");
    }
}

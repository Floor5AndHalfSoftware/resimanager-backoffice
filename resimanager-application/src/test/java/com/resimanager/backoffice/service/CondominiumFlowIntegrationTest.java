package com.resimanager.backoffice.service;

import com.resimanager.backoffice.domain.model.Adjunto;
import com.resimanager.backoffice.domain.model.ArchivoAlmacenado;
import com.resimanager.backoffice.domain.model.ConfiguracionTarifa;
import com.resimanager.backoffice.domain.model.Conjunto;
import com.resimanager.backoffice.domain.model.Factura;
import com.resimanager.backoffice.domain.model.FacturaLinea;
import com.resimanager.backoffice.domain.model.GastoExtra;
import com.resimanager.backoffice.domain.model.GastoProrrateo;
import com.resimanager.backoffice.domain.model.Moneda;
import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.Propiedad;
import com.resimanager.backoffice.domain.model.Propietario;
import com.resimanager.backoffice.domain.model.RegistroPropietarioCommand;
import com.resimanager.backoffice.domain.model.Zona;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import com.resimanager.backoffice.domain.model.enums.TipoAdjunto;
import com.resimanager.backoffice.domain.model.enums.TipoUnidad;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
import com.resimanager.backoffice.domain.port.out.AdjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ConjuntoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ConfiguracionTarifaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FacturaLineaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FacturaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.FileStoragePort;
import com.resimanager.backoffice.domain.port.out.GastoExtraRepositoryPort;
import com.resimanager.backoffice.domain.port.out.GastoProrrateoRepositoryPort;
import com.resimanager.backoffice.domain.port.out.MonedaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PasswordEncoderPort;
import com.resimanager.backoffice.domain.port.out.PersonaRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropiedadRepositoryPort;
import com.resimanager.backoffice.domain.port.out.PropietarioRepositoryPort;
import com.resimanager.backoffice.domain.port.out.ZonaRepositoryPort;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaApartamento;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaCasaPuesto;
import com.resimanager.backoffice.service.calculadora.CalculadoraCuotaRegistry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Flujo extremo a extremo a nivel de servicios: estructura -> registro de propietario
 * -> tarifa -> gasto extra aprobado/aplicado -> emisión de factura con prorrateo.
 */
class CondominiumFlowIntegrationTest {

    private final ZonaRepositoryPort zonaPort = mock(ZonaRepositoryPort.class);
    private final ConjuntoRepositoryPort conjuntoPort = mock(ConjuntoRepositoryPort.class);
    private final PersonaRepositoryPort personaPort = mock(PersonaRepositoryPort.class);
    private final PropiedadRepositoryPort propiedadPort = mock(PropiedadRepositoryPort.class);
    private final PropietarioRepositoryPort propietarioPort = mock(PropietarioRepositoryPort.class);
    private final ConfiguracionTarifaRepositoryPort tarifaPort = mock(ConfiguracionTarifaRepositoryPort.class);
    private final MonedaRepositoryPort monedaPort = mock(MonedaRepositoryPort.class);
    private final GastoExtraRepositoryPort gastoPort = mock(GastoExtraRepositoryPort.class);
    private final GastoProrrateoRepositoryPort prorrateoPort = mock(GastoProrrateoRepositoryPort.class);
    private final AdjuntoRepositoryPort adjuntoPort = mock(AdjuntoRepositoryPort.class);
    private final FileStoragePort storagePort = mock(FileStoragePort.class);
    private final FacturaRepositoryPort facturaPort = mock(FacturaRepositoryPort.class);
    private final FacturaLineaRepositoryPort lineaPort = mock(FacturaLineaRepositoryPort.class);
    private final PasswordEncoderPort encoder = mock(PasswordEncoderPort.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    private final ZonaService zonaService = new ZonaService(zonaPort, conjuntoPort, personaPort);
    private final RegistroService registroService = new RegistroService(personaPort, conjuntoPort,
            propiedadPort, zonaPort, propietarioPort, encoder, auditoria, mock(ContextoAccesoService.class));
    private final TarifaService tarifaService = new TarifaService(tarifaPort, monedaPort, personaPort, auditoria);
    private final GastoExtraService gastoService = new GastoExtraService(gastoPort, prorrateoPort, adjuntoPort,
            propiedadPort, monedaPort, personaPort, storagePort, new ProrrateoService(), auditoria);
    private final CalculadoraCuotaRegistry registry = new CalculadoraCuotaRegistry(
            List.of(new CalculadoraCuotaApartamento(), new CalculadoraCuotaCasaPuesto()));
    private final FacturacionService facturacionService = new FacturacionService(propiedadPort, facturaPort,
            lineaPort, prorrateoPort, gastoPort, tarifaService, registry, mock(com.resimanager.backoffice.domain.port.in.MonedaUseCase.class),
            personaPort, auditoria);

    @Test
    void flujoCompletoDeCondominio() {
        Persona admin = new Persona();
        admin.setId(1);
        when(personaPort.buscarPorUsuario("admin")).thenReturn(Optional.of(admin));
        when(personaPort.buscarPorId(1)).thenReturn(Optional.of(admin));

        Conjunto conjunto = new Conjunto();
        conjunto.setId(1);
        conjunto.setConjNombre("Residencial Demo");
        when(conjuntoPort.buscarPorId(1)).thenReturn(Optional.of(conjunto));

        Moneda moneda = new Moneda();
        moneda.setId(2);
        when(monedaPort.buscarPorId(2)).thenReturn(Optional.of(moneda));

        // 1. Estructura
        AtomicReference<Zona> zonaRef = new AtomicReference<>();
        when(zonaPort.guardar(any())).thenAnswer(inv -> {
            Zona z = inv.getArgument(0);
            if (z.getId() == null) z.setId(3);
            zonaRef.set(z);
            return z;
        });
        Zona zona = zonaService.crearZona(1, TipoZona.EDIFICIO, "Torre A", 10, 4, 0, "admin", "TEST");
        when(zonaPort.buscarPorId(3)).thenReturn(Optional.of(zona));
        when(zonaPort.listarActivasPorConjunto(1)).thenReturn(List.of(zona));

        // 2. Unidad
        Propiedad apto = new Propiedad();
        apto.setPpid(10);
        apto.setPpConjId(1);
        apto.setPpZonId(3);
        apto.setPpNumero("A-501");
        apto.setPpTipoUnidad(TipoUnidad.APARTAMENTO);
        apto.setPpAreaM2(new BigDecimal("80.00"));
        apto.setPpHabitaciones(3);
        apto.setPpCoefParticipacion(new BigDecimal("1.00000000"));
        when(propiedadPort.buscarPorId(10)).thenReturn(Optional.of(apto));
        when(propiedadPort.listarActivasPorConjunto(1)).thenReturn(List.of(apto));
        when(propiedadPort.listarActivasPorZona(3)).thenReturn(List.of(apto));

        // 3. Registro de propietario
        when(personaPort.existePorDocumento(anyString())).thenReturn(false);
        when(personaPort.existePorUsuario(anyString())).thenReturn(false);
        when(personaPort.existePorEmail(anyString())).thenReturn(false);
        when(encoder.codificar(anyString())).thenReturn("hash");
        when(personaPort.guardar(any())).thenAnswer(inv -> {
            Persona p = inv.getArgument(0);
            p.setId(50);
            return p;
        });
        when(propietarioPort.guardar(any())).thenAnswer(inv -> {
            Propietario p = inv.getArgument(0);
            p.setId(60);
            return p;
        });
        Persona propietario = registroService.autorregistrar(new RegistroPropietarioCommand(
                1, 10, "V-12345678", "Ana", "Perez", "04140000000",
                "ana@example.com", "aperez", "clave1234", new BigDecimal("100.00")), "TEST");
        assertThat(propietario.getId()).isEqualTo(50);

        // 4. Tarifa
        AtomicReference<ConfiguracionTarifa> tarifaRef = new AtomicReference<>();
        when(tarifaPort.listarPorAmbito(1, 3)).thenReturn(List.of());
        when(tarifaPort.guardar(any())).thenAnswer(inv -> {
            ConfiguracionTarifa t = inv.getArgument(0);
            t.setId(7);
            tarifaRef.set(t);
            return t;
        });
        ConfiguracionTarifa tarifa = tarifaService.crear(1, 3, 2, new BigDecimal("100.00"),
                new BigDecimal("2.000000"), new BigDecimal("10.000000"), new BigDecimal("1.00"),
                LocalDate.of(2026, 1, 1), null, "admin", "TEST");
        when(tarifaPort.buscarVigente(eq(1), eq(3), any(LocalDate.class))).thenReturn(Optional.of(tarifa));

        // 5. Gasto extra con soportes, aprobación y prorrateo
        when(gastoPort.guardar(any())).thenAnswer(inv -> {
            GastoExtra g = inv.getArgument(0);
            if (g.getId() == null) g.setId(1);
            return g;
        });
        when(storagePort.guardar(any(), anyString(), anyString()))
                .thenReturn(new ArchivoAlmacenado("gastos/soporte", "a".repeat(64), 10));
        List<Adjunto> adjuntos = new ArrayList<>();
        when(adjuntoPort.guardar(any())).thenAnswer(inv -> {
            Adjunto a = inv.getArgument(0);
            a.setId(70 + adjuntos.size());
            adjuntos.add(a);
            return a;
        });
        when(adjuntoPort.listarPorGasto(1)).thenAnswer(inv -> adjuntos);

        GastoExtra gasto = gastoService.crear(1, 3, "Reparación bomba", new BigDecimal("1000.00"),
                2, LocalDate.of(2026, 12, 1), "admin", "TEST");
        when(gastoPort.buscarPorId(1)).thenReturn(Optional.of(gasto));
        gastoService.agregarAdjunto(1, TipoAdjunto.DANO, "foto".getBytes(), "dano.jpg", "image/jpeg", "admin", "TEST");
        gastoService.agregarAdjunto(1, TipoAdjunto.FACTURA, "factura".getBytes(), "factura.pdf", "application/pdf", "admin", "TEST");
        gastoService.agregarAdjunto(1, TipoAdjunto.PRESUPUESTO, "pres".getBytes(), "pres.pdf", "application/pdf", "admin", "TEST");
        gastoService.aprobar(1, "admin", "TEST");

        List<GastoProrrateo> prorrateos = new ArrayList<>();
        when(prorrateoPort.guardar(any())).thenAnswer(inv -> {
            GastoProrrateo p = inv.getArgument(0);
            prorrateos.add(p);
            return p;
        });
        when(prorrateoPort.listarPorPropiedad(10)).thenAnswer(inv -> prorrateos);
        gastoService.aplicar(1, "2026-12", "admin", "TEST");
        assertThat(gasto.getEstado()).isEqualTo(EstadoGasto.APLICADO);

        // 6. Emisión de factura con desglose + gasto extra
        when(facturaPort.buscarActivaPorPropiedadYPeriodo(10, "2026-12")).thenReturn(Optional.empty());
        List<Factura> facturas = new ArrayList<>();
        when(facturaPort.guardar(any())).thenAnswer(inv -> {
            Factura f = inv.getArgument(0);
            f.setId(100);
            facturas.add(f);
            return f;
        });
        List<FacturaLinea> lineas = new ArrayList<>();
        when(lineaPort.guardar(any())).thenAnswer(inv -> {
            lineas.add(inv.getArgument(0));
            return inv.getArgument(0);
        });

        List<Factura> generadas = facturacionService.generar(1, 3, "2026-12", null, "admin", "TEST");

        assertThat(generadas).hasSize(1);
        Factura factura = generadas.get(0);
        // base 100 + area 160 + habitaciones 30 + plataforma 1 + gasto 1000
        assertThat(factura.getTotal()).isEqualByComparingTo("1291.00");
        assertThat(lineas).hasSize(5);
        assertThat(lineas).extracting(l -> l.getConcepto().name())
                .containsExactlyInAnyOrder("BASE", "AREA", "HABITACIONES", "PLATAFORMA", "GASTO_EXTRA");
    }
}

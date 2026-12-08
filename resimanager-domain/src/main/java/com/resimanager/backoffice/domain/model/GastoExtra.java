package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.enums.EstadoGasto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Gasto extra o de mantenimiento con ciclo de aprobacion y prorrateo.
 */
@Getter
@Setter
@Entity
@Table(name = "\"GastoExtra\"")
public class GastoExtra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "gexid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "gex_conj_id", nullable = false)
    private Integer conjId;

    @Column(name = "gex_zon_id")
    private Integer zonId;

    @Size(max = 200)
    @NotNull
    @Column(name = "gex_descripcion", nullable = false, length = 200)
    private String descripcion;

    @NotNull
    @Column(name = "gex_monto_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal montoTotal;

    @NotNull
    @Column(name = "gex_moneda_id", nullable = false)
    private Integer monedaId;

    @NotNull
    @Column(name = "gex_fecha", nullable = false)
    private LocalDate fecha;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "gex_estado", nullable = false, length = 12)
    private EstadoGasto estado;

    @Size(max = 200)
    @Column(name = "gex_motivo_anulacion", length = 200)
    private String motivoAnulacion;

    @Size(max = 7)
    @Column(name = "gex_periodo_aplicado", length = 7)
    private String periodoAplicado;

    @NotNull
    @Column(name = "gex_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "gex_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "gex_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "gex_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "gex_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "gex_est_mod", nullable = false, length = 40)
    private String estMod;

    public void transicionarA(EstadoGasto destino) {
        boolean permitido = switch (estado) {
            case BORRADOR -> destino == EstadoGasto.APROBADO || destino == EstadoGasto.ANULADO;
            case APROBADO -> destino == EstadoGasto.APLICADO || destino == EstadoGasto.ANULADO;
            case APLICADO, ANULADO -> false;
        };
        if (!permitido) {
            throw new DomainException("Transicion de gasto no permitida: " + estado + " -> " + destino);
        }
        this.estado = destino;
    }
}

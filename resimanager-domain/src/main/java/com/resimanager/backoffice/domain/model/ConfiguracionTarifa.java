package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.exception.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Tarifa base y factores de calculo por ambito (zona o conjunto) con vigencia temporal.
 */
@Getter
@Setter
@Entity
@Table(name = "\"ConfiguracionTarifa\"")
public class ConfiguracionTarifa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cftid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "cft_conj_id", nullable = false)
    private Integer conjId;

    @Column(name = "cft_zon_id")
    private Integer zonId;

    @NotNull
    @Column(name = "cft_moneda_id", nullable = false)
    private Integer monedaId;

    @NotNull
    @Column(name = "cft_cuota_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal cuotaBase;

    @NotNull
    @Column(name = "cft_factor_area", nullable = false, precision = 14, scale = 6)
    private BigDecimal factorArea;

    @Column(name = "cft_factor_habitacion", precision = 14, scale = 6)
    private BigDecimal factorHabitacion;

    @NotNull
    @Column(name = "cft_tarifa_plataforma", nullable = false, precision = 14, scale = 2)
    private BigDecimal tarifaPlataforma;

    @NotNull
    @Column(name = "cft_vigencia_desde", nullable = false)
    private LocalDate vigenciaDesde;

    @Column(name = "cft_vigencia_hasta")
    private LocalDate vigenciaHasta;

    @Size(max = 1)
    @NotNull
    @Column(name = "cft_sts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "cft_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "cft_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "cft_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "cft_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "cft_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "cft_est_mod", nullable = false, length = 40)
    private String estMod;

    public void validar() {
        if (cuotaBase == null || cuotaBase.signum() < 0) {
            throw new DomainException("La cuota base no puede ser negativa");
        }
        if (factorArea == null || factorArea.signum() < 0) {
            throw new DomainException("El factor de area no puede ser negativo");
        }
        if (factorHabitacion != null && factorHabitacion.signum() < 0) {
            throw new DomainException("El factor de habitacion no puede ser negativo");
        }
        if (tarifaPlataforma == null || tarifaPlataforma.signum() < 0) {
            throw new DomainException("La tarifa de plataforma no puede ser negativa");
        }
        if (vigenciaDesde == null) {
            throw new DomainException("La vigencia desde es obligatoria");
        }
        if (vigenciaHasta != null && vigenciaHasta.isBefore(vigenciaDesde)) {
            throw new DomainException("La vigencia hasta no puede ser anterior a la vigencia desde");
        }
    }

    public boolean vigenteEn(LocalDate fecha) {
        return !fecha.isBefore(vigenciaDesde)
                && (vigenciaHasta == null || !fecha.isAfter(vigenciaHasta));
    }

    public boolean solapaCon(LocalDate desde, LocalDate hasta) {
        LocalDate otroFin = hasta != null ? hasta : LocalDate.MAX;
        LocalDate esteFin = vigenciaHasta != null ? vigenciaHasta : LocalDate.MAX;
        return !esteFin.isBefore(desde) && !otroFin.isBefore(vigenciaDesde);
    }
}

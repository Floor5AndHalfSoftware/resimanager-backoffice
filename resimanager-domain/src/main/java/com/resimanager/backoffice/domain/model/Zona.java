package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.exception.DomainException;
import com.resimanager.backoffice.domain.model.enums.TipoZona;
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

import java.time.OffsetDateTime;

/**
 * Zona estructural de un conjunto: torre (edificio), casas o estacionamiento.
 */
@Getter
@Setter
@Entity
@Table(name = "\"Zona\"")
public class Zona {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "zonid", nullable = false)
    private Integer id;

    @NotNull
    @Column(name = "zon_conj_id", nullable = false)
    private Integer conjId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "zon_tipo", nullable = false, length = 20)
    private TipoZona tipo;

    @Size(max = 80)
    @NotNull
    @Column(name = "zon_nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "zon_pisos")
    private Integer pisos;

    @Column(name = "zon_unidades_por_piso")
    private Integer unidadesPorPiso;

    @NotNull
    @Column(name = "zon_orden", nullable = false)
    private Integer orden;

    @Size(max = 1)
    @NotNull
    @Column(name = "zon_sts", nullable = false, length = 1)
    private String sts;

    @NotNull
    @Column(name = "zon_usr_crea", nullable = false)
    private Integer usrCrea;

    @NotNull
    @Column(name = "zon_fch_hor_crea", nullable = false)
    private OffsetDateTime fchHorCrea;

    @Size(max = 40)
    @NotNull
    @Column(name = "zon_est_crea", nullable = false, length = 40)
    private String estCrea;

    @NotNull
    @Column(name = "zon_usr_mod", nullable = false)
    private Integer usrMod;

    @NotNull
    @Column(name = "zon_fch_hor_mod", nullable = false)
    private OffsetDateTime fchHorMod;

    @Size(max = 40)
    @NotNull
    @Column(name = "zon_est_mod", nullable = false, length = 40)
    private String estMod;

    /**
     * Valida que la configuracion estructural sea coherente con el tipo de zona.
     */
    public void validarEstructura() {
        if (tipo == TipoZona.EDIFICIO) {
            if (pisos == null || pisos <= 0) {
                throw new DomainException("Una zona EDIFICIO requiere una cantidad de pisos mayor a cero");
            }
            if (unidadesPorPiso == null || unidadesPorPiso <= 0) {
                throw new DomainException("Una zona EDIFICIO requiere unidades por piso mayores a cero");
            }
        } else {
            pisos = null;
            unidadesPorPiso = null;
        }
    }
}

package com.resimanager.backoffice.domain.model;

import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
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
 * Registro de auditoria de una operacion critica.
 */
@Getter
@Setter
@Entity
@Table(name = "log_operacion")
public class LogOperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lop_id", nullable = false)
    private Integer id;

    @Size(max = 80)
    @NotNull
    @Column(name = "lop_tabla", nullable = false, length = 80)
    private String tabla;

    @Size(max = 80)
    @Column(name = "lop_registro_id", length = 80)
    private String registroId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "lop_operacion", nullable = false, length = 10)
    private OperacionAuditoria operacion;

    @Column(name = "lop_usuario")
    private Integer usuarioId;

    @NotNull
    @Column(name = "lop_fecha", nullable = false)
    private OffsetDateTime fecha;

    @Size(max = 2000)
    @Column(name = "lop_detalle", length = 2000)
    private String detalle;

    @Size(max = 45)
    @Column(name = "lop_ip", length = 45)
    private String ip;
}

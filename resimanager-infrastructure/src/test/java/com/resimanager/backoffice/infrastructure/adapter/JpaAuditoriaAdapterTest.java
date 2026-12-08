package com.resimanager.backoffice.infrastructure.adapter;

import com.resimanager.backoffice.domain.model.LogOperacion;
import com.resimanager.backoffice.domain.model.enums.OperacionAuditoria;
import com.resimanager.backoffice.infrastructure.persistence.repository.LogOperacionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(JpaAuditoriaAdapter.class)
@Sql(scripts = "/log-operacion-schema.sql")
class JpaAuditoriaAdapterTest {

    @Autowired
    private JpaAuditoriaAdapter adapter;

    @Autowired
    private LogOperacionRepository repository;

    private LogOperacion log(OperacionAuditoria operacion) {
        LogOperacion log = new LogOperacion();
        log.setTabla("Factura");
        log.setRegistroId("10");
        log.setOperacion(operacion);
        log.setUsuarioId(1);
        log.setFecha(OffsetDateTime.now());
        log.setDetalle("prueba");
        log.setIp("127.0.0.1");
        return log;
    }

    @Test
    void registraAltaModificacionYAnulacion() {
        adapter.guardar(log(OperacionAuditoria.INS));
        adapter.guardar(log(OperacionAuditoria.MOD));
        adapter.guardar(log(OperacionAuditoria.ANI));

        assertThat(repository.findAll())
                .hasSize(3)
                .extracting(l -> l.getOperacion().name())
                .containsExactlyInAnyOrder("INS", "MOD", "ANI");
    }
}

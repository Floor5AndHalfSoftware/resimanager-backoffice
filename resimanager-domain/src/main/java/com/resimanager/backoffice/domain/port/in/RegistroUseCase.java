package com.resimanager.backoffice.domain.port.in;

import com.resimanager.backoffice.domain.model.Persona;
import com.resimanager.backoffice.domain.model.RegistroPropietarioCommand;

/**
 * Casos de uso de incorporacion de propietarios.
 */
public interface RegistroUseCase {

    Persona autorregistrar(RegistroPropietarioCommand command, String estacion);

    Persona registrarAsistido(RegistroPropietarioCommand command, String ejecutor, String estacion);
}

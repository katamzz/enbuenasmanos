package com.enbuenasmanos.model;

import org.junit.jupiter.api.Test;

import static com.enbuenasmanos.model.Datos.AHORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** PIN de la ficha y requisitos de verificación del cuidador (RN-01). */
class FichaYCuidadorTest {

    @Test
    void elPinDebeTener4a6NumerosYCoincidir() {
        assertThat(AdultoMayor.validarPin("12", "12")).contains("4 a 6");
        assertThat(AdultoMayor.validarPin("1234", "1235")).contains("no coinciden");
        assertThat(AdultoMayor.validarPin("1111", "1111")).contains("menos obvio");
        assertThat(AdultoMayor.validarPin("2580", "2580")).isNull();
    }

    @Test
    void unCuidadorNuevoNoCumpleLosRequisitos() {
        CuidadorPerfil c = new CuidadorPerfil();
        assertThat(c.faltantes()).anyMatch(f -> f.contains("cédula")).anyMatch(f -> f.contains("Referencias (0 de 2)"));
    }

    @Test
    void validaLosDatosDelPerfilYLosDocumentos() {
        CuidadorPerfil c = new CuidadorPerfil();
        assertThatThrownBy(() -> c.actualizarPerfil("12a", "Enfermería", 3)).isInstanceOf(IllegalArgumentException.class);
        c.actualizarPerfil(" 1098765432 ", "Auxiliar de enfermería", 3);
        assertThat(c.getCedula()).isEqualTo("1098765432");
        assertThatThrownBy(() -> c.agregarDocumento(TipoDocumento.CEDULA, "a.exe", "application/x-msdownload", 3,
                new byte[]{1, 2, 3}, null, AHORA.toLocalDate())).hasMessageContaining("PDF");
        c.setEstado(EstadoCuidador.RECHAZADO);
        c.agregarDocumento(TipoDocumento.CEDULA, "cedula.pdf", "application/pdf", 3, new byte[]{1, 2, 3}, null, AHORA.toLocalDate());
        assertThat(c.getEstado()).isEqualTo(EstadoCuidador.PENDIENTE);
    }
}

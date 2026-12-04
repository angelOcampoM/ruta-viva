package mx.utez.rutaviva.seguridad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IntentosLoginTest {

    private final IntentosLogin intentos = new IntentosLogin();

    @Test
    void bloqueaAlQuintoFalloSoloEseCorreo() {
        for (int i = 0; i < IntentosLogin.MAXIMO - 1; i++) {
            intentos.fallo("a@x.mx");
        }
        assertFalse(intentos.bloqueado("a@x.mx"));
        intentos.fallo("a@x.mx");
        assertTrue(intentos.bloqueado("a@x.mx"));
        assertFalse(intentos.bloqueado("b@x.mx"));
    }

    @Test
    void unLoginCorrectoReiniciaLaCuenta() {
        for (int i = 0; i < IntentosLogin.MAXIMO; i++) {
            intentos.fallo("a@x.mx");
        }
        intentos.exito("a@x.mx");
        assertFalse(intentos.bloqueado("a@x.mx"));
    }
}

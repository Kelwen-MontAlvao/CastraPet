package br.com.castrapet.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentosTest {

    @Test
    void cpfValidoAceitaComOuSemMascara() {
        assertTrue(Documentos.cpfValido("529.982.247-25"));
        assertTrue(Documentos.cpfValido("52998224725"));
    }

    @Test
    void cpfInvalidoRejeitaDigitoErradoSequenciasETamanho() {
        assertFalse(Documentos.cpfValido("529.982.247-24"));
        assertFalse(Documentos.cpfValido("111.111.111-11"));
        assertFalse(Documentos.cpfValido("123"));
        assertFalse(Documentos.cpfValido(null));
    }

    @Test
    void telefoneExigeDddENoveParaCelular() {
        assertTrue(Documentos.telefoneValido("(19) 9 8765-4321"));
        assertTrue(Documentos.telefoneValido("(19) 3234-5678"));
        assertFalse(Documentos.telefoneValido("(19) 8 8765-4321"));
        assertFalse(Documentos.telefoneValido("(09) 9 8765-4321"));
        assertFalse(Documentos.telefoneValido("12345"));
    }

    @Test
    void senhaExigeTamanhoLetraENumero() {
        assertTrue(Documentos.senhaValida("abcdef12"));
        assertFalse(Documentos.senhaValida("abcdefgh"));
        assertFalse(Documentos.senhaValida("12345678"));
        assertFalse(Documentos.senhaValida("ab12"));
        assertFalse(Documentos.senhaValida("a1".repeat(40)));
        assertFalse(Documentos.senhaValida(null));
    }

    @Test
    void digitosRemoveMascara() {
        assertEquals("19987654321", Documentos.digitos("(19) 9 8765-4321"));
        assertEquals("", Documentos.digitos(null));
    }
}

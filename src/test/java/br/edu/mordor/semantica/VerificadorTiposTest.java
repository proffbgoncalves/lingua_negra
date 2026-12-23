package br.edu.mordor.semantica;

import br.edu.mordor.ast.Ast.*;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

class VerificadorTiposTest extends BaseSemanticaTest {
    private Analise tipos(String globais, String corpo) {
        var a = resolver(programa(globais, "", corpo));
        ok(a);
        VerificadorTipos.verificar(a);
        return a;
    }

    @ParameterizedTest
    @CsvSource(delimiter=';', value={
        "ashuk;1 + 2;3", "ashum<8>;-128;-128", "ashum;ashum(-2.9);-2",
        "ashum;-7 / 2;-3", "ashum;-7 % 2;-1", "ashuk;burzuk<8>(15);240",
        "ashuk;gimbuk<8>(128,7);1", "nazgum;nazgum(1,2);500",
        "nazgum;nazgum(100000000000000000000,100000000000000000000);1000",
        "ashuk<32>;0xFFFFFFFF;4294967295", "ashuk;aghuk<8>(15,3);3"})
    void valores(String tipo, String expr, String resultado) {
        var a = tipos("krimp " + tipo + " x = " + expr + ";", "");
        ok(a);
        assertEquals(new BigInteger(resultado), a.constante(a.programa().globais().getFirst()).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource(delimiter=';', value={
        "ashuk;255+1-1;I-RANGE", "ashum;ashuk(1);T-TIPO", "ashum<8>;128;I-RANGE",
        "ashum<8>;-128 / -1;I-RANGE", "ashum<8>;-128 % -1;I-RANGE", "ashum;1/0;I-ZERO",
        "ashuk;thrakuk<8>(128,1);I-RANGE", "ashuk;gimbuk<8>(1,8);B-SHIFT",
        "ashuk;gimbuk<8>(1,-1);B-SHIFT", "nazgum;nazgum(1,3);T-RANGE",
        "nazgum;nazgum(1,0);T-RANGE", "nazgum;nazgum(0,1)-nazgum(1,1);T-RANGE",
        "ashum_nazg;1.0 + 2;T-TIPO", "ashum_nazg;1.0 % 2.0;T-OP",
        "ashum_nazg;1.0 / -0.0;F-ZERO", "ashum_nazg;1e39;F-RANGE",
        "ashum;ashum(2147483648.0);I-RANGE", "ashuk;ashuk(256);I-RANGE",
        "ashburz;ashburz(1);T-CONV", "ashburz;gimb_nazgum == gimb_nazgum;T-OP"})
    void erros(String tipo, String expr, String codigo) {
        var a = tipos("", tipo + " x = " + expr + ";");
        erro(a, codigo);
        assertEquals(1, a.erros().size());
        assertEquals(5, a.erros().getFirst().posicao().linha());
    }

    @Test void contextoEConstantes() {
        ok(tipos("krimp ashuk a = 2; ashuk b = a + 1;", "ashburz c = 2 + 1 < b;"));
        erro(tipos("ashuk a;", ""), "T-INICIAL");
        erro(tipos("ashuk a = 1;", "krimp ashuk c = a;"), "T-CONST");
        erro(tipos("", "krimp ashuk_burz x = gimbatul;"), "T-CONST");
        ok(tipos("nazgum<gimb_nazgum> antes;", "nazgum d = gimb_nazgum - antes;"));
        assertEquals(BigInteger.valueOf(11), VerificadorTipos.diferencaInstantes(
                BigInteger.valueOf(5), new BigInteger("4294967290")));
    }
}

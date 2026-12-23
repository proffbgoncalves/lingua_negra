package br.edu.mordor.semantica;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VerificadorRecursosTest extends BaseSemanticaTest {
    private Analise recursos(String pinos, String setup, String loop) {
        var a = resolver("lûg ishi {" + pinos + "} ash_durb ishi {" + setup + "} durbatulûk ishi {" + loop + "}");
        ok(a);
        VerificadorRecursos.verificar(a);
        return a;
    }

    @ParameterizedTest
    @CsvSource(delimiter='|', value={
        "gimbat x = nazg(54); gimbat_ashum y = nazg_ashum(0); | P-DUP",
        "thrakat_ashuk x = nazg(22): 1; | P-PWM",
        "thrakat x = nazg(13); | P-INICIAL", "gimbat x = nazg(4): 0; | P-INICIAL",
        "gimbat x = nazg(70); | P-FAIXA", "gimbat_ashum x = nazg_ashum(16); | P-FAIXA",
        "gimbat x = nazg_ashum(0); | P-BANCO", "gimbat_ashum x = nazg(1); | P-BANCO"})
    void pinosInvalidos(String pinos, String codigo) { erro(recursos(pinos, "", ""), codigo); }

    @Test void pinosValidos() {
        ok(recursos("thrakat_ashuk pwm = nazg(44): 0; gimbat_ashum sensor = nazg_ashum(15);",
                "", "thrak thrak_ashuk pwm 1; ashuk<16> x = gimb_ashum sensor;"));
        ok(recursos("gimbat_ash botao = nazg(69);", "", "burzash x = gimb_burzash botao;"));
        erro(recursos("gimbat botao = nazg(2);", "", "ashuk<16> x = gimb_ashum botao;"), "P-CAP");
        erro(recursos("gimbat botao = nazg(2);", "", "thrak thrak_burzash búrz ul botao;"), "P-CAP");
    }

    @Test void serial() {
        ok(recursos("", "ash_nazg 115200;", "thrak thrak_nazg 2;"));
        erro(recursos("", "ash_nazg 123;", ""), "S-TAXA");
        erro(recursos("", "ash_nazg 9600; ash_nazg 9600;", ""), "S-ORDEM");
        erro(recursos("", "ashuk x = 0; ash_nazg 9600;", ""), "S-ORDEM");
        erro(recursos("", "", "gimb gimbatul ul b ishi {}"), "S-INICIO");
        for (int i : new int[]{0,1}) {
            erro(recursos("gimbat pin = nazg(" + i + ");", "ash_nazg 9600;", ""), "P-SERIAL");
        }
        var a = resolver(programa("durb durb_burz f() ishi { thrak thrak_nazg 1; }", "", ""));
        VerificadorRecursos.verificar(a);
        erro(a, "S-INICIO");
    }
}

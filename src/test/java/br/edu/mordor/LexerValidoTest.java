package br.edu.mordor;

import static org.junit.jupiter.api.Assertions.*;

import br.edu.mordor.frontend.ColetorErros;
import br.edu.mordor.frontend.ErrosLexicos;
import java.text.Normalizer;
import java.util.List;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;
import org.junit.jupiter.api.Test;

/** Entradas válidas: confere nome do token, lexema, linha e coluna (seção 23.1). */
class LexerValidoTest {

    /** As 59 palavras reservadas, copiadas da tabela da seção 5 do enunciado. */
    private static final String PALAVRAS = """
            lûg HARDWARE
            ash_durb SETUP
            durbatulûk LOOP
            krimp CONST
            durb FUNCTION
            thrakul RETURN
            ishi IN
            ashum INT_TYPE
            ashuk BYTE_TYPE
            ashburz BOOL_TYPE
            burzash LEVEL_TYPE
            nazgum TIME_TYPE
            nazg_ul TEXT_TYPE
            ashuk_burz OPTIONAL_BYTE_TYPE
            durb_burz VOID
            ashum_nazg FLOAT
            ash TRUE
            burzum FALSE
            burz_ash HIGH
            búrz LOW
            gimb IF
            gimb_burz ELSE
            gimbul SWITCH
            gimb_ash CASE
            durb_gimb WHILE
            durb_ash REPEAT
            durb_at DO
            durb_nazg FOR
            krimp_durb BREAK
            thrak_durb CONTINUE
            agh AND
            agh_ash OR
            agh_burz NOT
            thrak ACTION
            ul TO
            thrak_burzash DIGITAL_WRITE
            thrak_ashuk ANALOG_WRITE
            krimp_nazg DELAY
            gimb_burzash DIGITAL_READ
            gimb_ashum ANALOG_READ
            thrak_nazg SERIAL_PRINT
            thrak_nazgul SERIAL_PRINTLN
            thrak_ash SERIAL_WRITE
            ash_nazg SERIAL_BEGIN
            gimbatul SERIAL_READ
            gimb_nazgum MILLIS
            nazg DIGITAL_PIN
            nazg_ashum ANALOG_PIN
            gimbat INPUT
            gimbat_ash INPUT_PULLUP
            thrakat OUTPUT
            gimbat_ashum ANALOG_INPUT
            thrakat_ashuk PWM_OUTPUT
            aghuk BIT_AND
            aghuk_ash BIT_OR
            aghuk_burz BIT_XOR
            burzuk BIT_NOT
            thrakuk SHIFT_LEFT
            gimbuk SHIFT_RIGHT
            """;

    @Test
    void reconheceAs59PalavrasReservadas() {
        List<String> linhas = PALAVRAS.lines().toList();
        assertEquals(59, linhas.size());
        for (String linha : linhas) {
            String[] partes = linha.split(" ");
            assertEquals(List.of(partes[1] + " " + partes[0] + " 1:0"), tokens(partes[0]));
        }
    }

    @Test
    void palavraReservadaPodeSerPrefixoDeIdentificador() {
        for (String linha : PALAVRAS.lines().toList()) {
            String nome = linha.split(" ")[0] + "X";
            assertEquals(List.of("ID " + nome + " 1:0"), tokens(nome));
        }
        assertEquals(List.of("ID durbar 1:0"), tokens("durbar"));
    }

    @Test
    void formasSemAcentoSaoIdentificadoresComuns() {
        assertEquals(List.of("ID lug 1:0", "ID durbatuluk 1:4", "ID burz 1:15"),
                tokens("lug durbatuluk burz"));
    }

    @Test
    void reconhecePalavrasAcentuadasEmNfcENfd() {
        String nfc = "lûg durbatulûk búrz posição";
        String nfd = Normalizer.normalize(nfc, Normalizer.Form.NFD);
        assertNotEquals(nfc, nfd);

        List<String> nomes = List.of("HARDWARE", "LOOP", "LOW", "ID");
        assertEquals(nomes, lerTokens(nfc).stream().map(LexerValidoTest::nome).toList());
        assertEquals(nomes, lerTokens(nfd).stream().map(LexerValidoTest::nome).toList());
    }

    @Test
    void reconheceIdentificadores() {
        assertEquals(List.of("ID contador 1:0", "ID calma_1 1:9", "ID _x 1:17", "ID posição 1:20"),
                tokens("contador calma_1 _x posição"));
    }

    @Test
    void reconheceNumeraisInteiros() {
        assertEquals(List.of("INT_LITERAL 0 1:0", "INT_LITERAL 25 1:2", "INT_LITERAL 0b1010 1:5",
                        "INT_LITERAL 0x0A 1:12", "INT_LITERAL 0xfF 1:17"),
                tokens("0 25 0b1010 0x0A 0xfF"));
    }

    @Test
    void reconheceNumeraisDePontoFlutuante() {
        assertEquals(List.of("FLOAT_LITERAL 0.5 1:0", "FLOAT_LITERAL 25.75 1:4",
                        "FLOAT_LITERAL 1e3 1:10", "FLOAT_LITERAL 2.5e-2 1:14",
                        "FLOAT_LITERAL 1E+3 1:21"),
                tokens("0.5 25.75 1e3 2.5e-2 1E+3"));
    }

    @Test
    void separaNumeralDeOperadorEDeColchete() {
        assertEquals(List.of("INT_LITERAL 1 1:0", "MINUS - 1:1", "INT_LITERAL 2 1:2"),
                tokens("1-2"));
        assertEquals(List.of("FLOAT_LITERAL 1.5 1:0", "PLUS + 1:3", "INT_LITERAL 2 1:4"),
                tokens("1.5+2"));
        assertEquals(List.of("ID v 1:0", "LBRACK [ 1:1", "INT_LITERAL 0 1:2", "RBRACK ] 1:3"),
                tokens("v[0]"));
    }

    @Test
    void reconheceStringComTodosOsEscapes() {
        // Em Mordor: "a\n\r\t\"\\b"
        String texto = "\"a\\n\\r\\t\\\"\\\\b\"";
        assertEquals(List.of("STRING_LITERAL " + texto + " 1:0"), tokens(texto));
    }

    @Test
    void preservaOConteudoDaString() {
        String nfc = "\"ação // não é comentário /* nem isto */\"";
        String nfd = Normalizer.normalize(nfc, Normalizer.Form.NFD);
        assertEquals(List.of("STRING_LITERAL " + nfc + " 1:0"), tokens(nfc));
        assertEquals(List.of("STRING_LITERAL " + nfd + " 1:0"), tokens(nfd));
    }

    @Test
    void reconheceOperadoresEDelimitadores() {
        List<String> nomes = lerTokens("== != <= >= = < > + - * / % : ; , ( ) { } [ ]")
                .stream().map(LexerValidoTest::nome).toList();
        assertEquals(List.of("EQ", "NEQ", "LE", "GE", "ASSIGN", "LT", "GT", "PLUS", "MINUS",
                "STAR", "SLASH", "PERCENT", "COLON", "SEMI", "COMMA", "LPAREN", "RPAREN",
                "LBRACE", "RBRACE", "LBRACK", "RBRACK"), nomes);
    }

    @Test
    void ignoraComentariosEMantemLinhaEColuna() {
        String texto = """
                // linha com "aspas
                ashum /* bloco
                  * de duas linhas **/ x; /**/
                  y /* a */ z
                """;
        assertEquals(List.of("INT_TYPE ashum 2:0", "ID x 3:23", "SEMI ; 3:24",
                "ID y 4:2", "ID z 4:12"), tokens(texto));
    }

    /** Cada token no formato "NOME lexema linha:coluna". */
    private static List<String> tokens(String texto) {
        return lerTokens(texto).stream()
                .map(t -> "%s %s %d:%d".formatted(nome(t), t.getText(),
                        t.getLine(), t.getCharPositionInLine()))
                .toList();
    }

    /** Lê todos os tokens e garante que não houve nenhum erro léxico. */
    private static List<? extends Token> lerTokens(String texto) {
        var erros = new ColetorErros("<teste>", "léxica");
        var lexer = new MordorLexer(CharStreams.fromString(texto));
        lexer.removeErrorListeners();
        lexer.addErrorListener(erros);
        var tokens = lexer.getAllTokens();
        assertEquals(List.of(), erros.erros());
        tokens.forEach(t -> assertTrue(ErrosLexicos.mensagem(t).isEmpty(), t.getText()));
        return tokens;
    }

    private static String nome(Token token) {
        return MordorLexer.VOCABULARY.getSymbolicName(token.getType());
    }
}

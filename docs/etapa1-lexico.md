# Etapa 1: analisador léxico

O lexer transforma o texto do programa em uma sequência de tokens. Este documento descreve
a gramática `src/main/antlr4/br/edu/mordor/MordorLexer.g4` e os testes da seção 23.1 do enunciado.

## Como gerar e executar

É preciso ter o JDK 21 e o Maven. Na pasta do projeto:

```
mvn clean test
mvn -q compile exec:java "-Dexec.args=--tokens exemplos/minimo.mrd"
```

O primeiro comando gera o lexer e o parser em `target/generated-sources/antlr4` e roda os testes.
O segundo lista os tokens de um arquivo. Os erros vão para a saída de erro, e o código de saída
é diferente de zero. Se os acentos aparecerem como `?`, defina a variável de ambiente
`MAVEN_OPTS` com o valor `-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`.

## O que o lexer reconhece

| Categoria | Tokens | Regra |
|---|---|---|
| Palavras reservadas | 59, com os nomes da tabela da seção 5 | grafia exata, em minúsculas |
| Identificadores | `ID` | começa com letra ou `_`; continua com letras, marcas de acento, algarismos ou `_` |
| Inteiros | `INT_LITERAL` | decimal sem zero à esquerda, `0b` com binário, `0x` com hexadecimal |
| Ponto flutuante | `FLOAT_LITERAL` | algarismos dos dois lados do ponto e expoente opcional; sem ponto, o expoente é obrigatório |
| Strings | `STRING_LITERAL` | aspas duplas, sem quebra de linha, com os escapes `\n`, `\r`, `\t`, `\"` e `\\` |
| Operadores | `EQ NEQ LE GE ASSIGN LT GT PLUS MINUS STAR SLASH PERCENT` | `== != <= >= = < > + - * / %` |
| Delimitadores | `COLON SEMI COMMA LPAREN RPAREN LBRACE RBRACE LBRACK RBRACK` | `: ; , ( ) { } [ ]` |
| Comentários e espaços | nenhum | são descartados, sem alterar a linha e a coluna dos tokens seguintes |

Quando mais de uma regra serve, o ANTLR escolhe a que reconhece o texto **mais longo**. Em caso de
empate, vale a que aparece **primeiro** na gramática. Por isso as palavras reservadas ficam antes
de `ID`: `durb` é `FUNCTION`, mas `durbar` é um identificador.

O sinal negativo não faz parte do numeral: `1-2` gera `INT_LITERAL`, `MINUS` e `INT_LITERAL`.

## Vocabulário

As 59 palavras reservadas, com o token de cada uma e a ideia equivalente em outras linguagens:

**Estrutura**

| Palavra | Token | Significado |
|---|---|---|
| `lûg` | `HARDWARE` | bloco dos recursos da placa |
| `ash_durb` | `SETUP` | bloco executado uma vez, no início |
| `durbatulûk` | `LOOP` | bloco repetido enquanto a placa estiver ligada |
| `ishi` | `IN` | vem antes da `{` de um bloco |
| `krimp` | `CONST` | declara uma constante |
| `durb` | `FUNCTION` | declara uma função ou um procedimento |
| `thrakul` | `RETURN` | retorna de uma rotina |

**Tipos**

| Palavra | Token | Significado |
|---|---|---|
| `ashum` | `INT_TYPE` | inteiro com sinal; 32 bits se a largura não for informada |
| `ashuk` | `BYTE_TYPE` | inteiro sem sinal; 8 bits se a largura não for informada |
| `ashum_nazg` | `FLOAT` | número com casas decimais |
| `ashburz` | `BOOL_TYPE` | verdadeiro ou falso |
| `burzash` | `LEVEL_TYPE` | nível de um pino: alto ou baixo |
| `nazgum` | `TIME_TYPE` | duração |
| `nazg_ul` | `TEXT_TYPE` | texto |
| `ashuk_burz` | `OPTIONAL_BYTE_TYPE` | byte que pode não existir, como na leitura da serial |
| `durb_burz` | `VOID` | rotina que não devolve valor |

**Valores**

| Palavra | Token | Significado |
|---|---|---|
| `ash` | `TRUE` | verdadeiro |
| `burzum` | `FALSE` | falso |
| `burz_ash` | `HIGH` | nível alto |
| `búrz` | `LOW` | nível baixo |

**Decisões e laços**

| Palavra | Token | Significado |
|---|---|---|
| `gimb` | `IF` | se |
| `gimb_burz` | `ELSE` | senão; também é o caso padrão de `gimbul` |
| `gimbul` | `SWITCH` | seleção entre casos |
| `gimb_ash` | `CASE` | um caso da seleção |
| `durb_gimb` | `WHILE` | enquanto |
| `durb_at` | `DO` | faça ... enquanto |
| `durb_nazg` | `FOR` | laço com início, condição e atualização |
| `durb_ash` | `REPEAT` | repete um número de vezes |
| `krimp_durb` | `BREAK` | sai do laço |
| `thrak_durb` | `CONTINUE` | vai para a próxima repetição |

**Operadores lógicos e de bits**

| Palavra | Token | Significado |
|---|---|---|
| `agh` | `AND` | e |
| `agh_ash` | `OR` | ou |
| `agh_burz` | `NOT` | não |
| `aghuk` | `BIT_AND` | e, bit a bit |
| `aghuk_ash` | `BIT_OR` | ou, bit a bit |
| `aghuk_burz` | `BIT_XOR` | ou exclusivo, bit a bit |
| `burzuk` | `BIT_NOT` | inverte os bits |
| `thrakuk` | `SHIFT_LEFT` | desloca os bits para a esquerda |
| `gimbuk` | `SHIFT_RIGHT` | desloca os bits para a direita |

**Recursos da placa**

| Palavra | Token | Significado |
|---|---|---|
| `nazg` | `DIGITAL_PIN` | pino digital, como `nazg(13)` |
| `nazg_ashum` | `ANALOG_PIN` | canal analógico, como `nazg_ashum(0)` |
| `gimbat` | `INPUT` | entrada digital |
| `gimbat_ash` | `INPUT_PULLUP` | entrada digital com resistor de pull-up |
| `gimbat_ashum` | `ANALOG_INPUT` | entrada analógica |
| `thrakat` | `OUTPUT` | saída digital |
| `thrakat_ashuk` | `PWM_OUTPUT` | saída PWM |

**Ações e leituras**

| Palavra | Token | Significado |
|---|---|---|
| `thrak` | `ACTION` | vem antes de uma ação ou da chamada de um procedimento |
| `ul` | `TO` | indica o destino da escrita digital; em `gimb`, dá nome ao byte lido |
| `thrak_burzash` | `DIGITAL_WRITE` | escreve um nível em uma saída digital |
| `thrak_ashuk` | `ANALOG_WRITE` | escreve um valor em uma saída PWM |
| `gimb_burzash` | `DIGITAL_READ` | lê uma entrada digital |
| `gimb_ashum` | `ANALOG_READ` | lê uma entrada analógica |
| `krimp_nazg` | `DELAY` | espera uma duração |
| `gimb_nazgum` | `MILLIS` | instante atual, em milissegundos |
| `ash_nazg` | `SERIAL_BEGIN` | inicia a serial |
| `thrak_nazg` | `SERIAL_PRINT` | imprime |
| `thrak_nazgul` | `SERIAL_PRINTLN` | imprime e quebra a linha |
| `thrak_ash` | `SERIAL_WRITE` | envia um byte sem formatação |
| `gimbatul` | `SERIAL_READ` | lê um byte da serial, se houver |

## UTF-8, acentos, NFC e NFD

O arquivo é lido em UTF-8. Uma letra acentuada pode ser escrita de duas formas em Unicode:

- **NFC:** um código só, como `û` (U+00FB).
- **NFD:** a letra e a marca separadas, como `u` seguido de U+0302.

As duas aparecem iguais na tela, então o lexer precisa aceitar ambas:

- `lûg`, `durbatulûk` e `búrz` têm as duas grafias escritas na gramática.
- `ID` aceita as marcas de acento (`\p{M}`), então `posição` é um identificador nas duas formas.
- O texto **não é normalizado** antes do lexer. Assim, o conteúdo das strings não muda, e a coluna
  corresponde ao arquivo original.

Para comparar dois identificadores, como prevê a seção 5, o `Frontend` converte o texto de cada `ID`
para NFC logo depois do lexer. Os outros tokens guardam a forma que estava no arquivo.

As formas sem acento `lug`, `durbatuluk` e `burz` são identificadores comuns, e não palavras reservadas.

## Erros léxicos

O formato é `arquivo:linha:coluna [léxica] descrição`. A linha começa em 1 e a coluna em 0, como no ANTLR.

A seção 26.1 exige rejeitar o numeral inválido inteiro: `0b102` não pode virar `0b10` e `2`. Para isso,
a gramática tem quatro tokens para entradas inválidas:

| Token | Exemplo | Mensagem |
|---|---|---|
| `NUMERO_INVALIDO` | `0b102` | numeral inválido |
| `ESCAPE_INVALIDO` | `"Ola\q"` | escape inválido na string |
| `STRING_ABERTA` | `"Ola;` | string sem fechamento |
| `COMENTARIO_ABERTO` | `/* sem fim` | comentário sem fechamento |

A gramática só reconhece esses tokens. A classe `ErrosLexicos` define a mensagem de cada um, e o
`Frontend` a registra junto com os erros do próprio ANTLR, como o de um caractere desconhecido.
Se houver erro léxico, os erros do parser não são mostrados, porque seriam consequência dele.

## Exemplo

Entrada:

```
lûg ishi { thrakat led = nazg(13) : búrz; } // saída
ashum posição = 0x1F;
```

Tokens (nome, lexema, linha e coluna). O trecho serve para o lexer, mas não é um programa completo:

```
HARDWARE lûg 1:0
IN ishi 1:4
LBRACE { 1:9
OUTPUT thrakat 1:11
ID led 1:19
ASSIGN = 1:23
DIGITAL_PIN nazg 1:25
LPAREN ( 1:29
INT_LITERAL 13 1:30
RPAREN ) 1:32
COLON : 1:34
LOW búrz 1:36
SEMI ; 1:40
RBRACE } 1:42
INT_TYPE ashum 2:0
ID posição 2:6
ASSIGN = 2:14
INT_LITERAL 0x1F 2:16
SEMI ; 2:20
EOF <EOF> 3:0
```

## Testes

Resultado observado em `mvn clean test`: todos passaram. Os testes comparam o resultado
exato, então o valor observado é igual ao esperado em todas as linhas abaixo.

### Entradas válidas (`LexerValidoTest`)

| Objetivo | Entrada | Esperado e observado |
|---|---|---|
| 59 palavras reservadas | cada palavra da tabela da seção 5 | o token da tabela, em 1:0 |
| Palavra reservada como prefixo | `durbar`, e cada palavra seguida de `X` | `ID` |
| Formas sem acento | `lug durbatuluk burz` | três `ID` |
| NFC e NFD | `lûg durbatulûk búrz posição` | `HARDWARE LOOP LOW ID` nas duas formas |
| Identificadores | `contador calma_1 _x posição` | quatro `ID` |
| Inteiros | `0 25 0b1010 0x0A 0xfF` | cinco `INT_LITERAL` |
| Ponto flutuante | `0.5 25.75 1e3 2.5e-2 1E+3` | cinco `FLOAT_LITERAL` |
| Numeral junto de símbolos | `1-2`, `1.5+2`, `v[0]` | numerais e símbolos separados |
| Escapes | `"a\n\r\t\"\\b"` | um `STRING_LITERAL` |
| String preservada | `"ação // não é comentário /* nem isto */"` | lexema sem alteração, em NFC e NFD |
| Operadores e delimitadores | os 21 símbolos | um token para cada |
| Comentários e posição | comentários de linha e de bloco entre tokens | tokens com linha e coluna corretas |

### Entradas com erro (`LexerErroTest`)

Cada trecho fica na linha 2 de um programa válido. Todos devem gerar um único erro, na fase léxica.

| Trecho | Posição | Descrição esperada e observada |
|---|---|---|
| `ashuk valor = 0b102;` | 2:14 | numeral inválido: 0b102 |
| `ashuk valor = 0xFG;` | 2:14 | numeral inválido: 0xFG |
| `ashuk valor = 0x;` | 2:14 | numeral inválido: 0x |
| `ashuk valor = 007;` | 2:14 | numeral inválido: 007 |
| `ashuk valor = 1.2.3;` | 2:14 | numeral inválido: 1.2.3 |
| `ashuk valor = 1e;` | 2:14 | numeral inválido: 1e |
| `ashuk valor = 0XFF;` | 2:14 | numeral inválido: 0XFF |
| `ashuk valor = 1_000;` | 2:14 | numeral inválido: 1_000 |
| `ashuk valor = 01.5;` | 2:14 | numeral inválido: 01.5 |
| `ashuk valor = 5.;` | 2:14 | numeral inválido: 5. |
| `ashuk valor = 1.5f;` | 2:14 | numeral inválido: 1.5f |
| `ashuk 2contador = 1;` | 2:6 | numeral inválido: 2contador |
| `thrak thrak_nazg "Ola;` | 2:17 | string sem fechamento: "Ola; |
| `thrak thrak_nazg "Ola\q";` | 2:17 | escape inválido na string: "Ola\q" |
| `/* comentario sem fim` | 2:0 | comentário sem fechamento |
| `ashuk valor = @;` | 2:14 | token recognition error at: '@' |
| `ashum_nazg valor = .5;` | 2:19 | token recognition error at: '.' |

Há também um teste com dois erros no mesmo arquivo (`007` e `"abc`), que confere se os dois são informados.

## Como alterar

**Para adicionar uma palavra reservada**, em `MordorLexer.g4`:

1. Crie a regra antes de `ID`. Se ela ficar depois, a palavra será lida como um identificador.
2. Se a palavra tiver acento, escreva as duas grafias, como em `HARDWARE: 'lûg' | 'lu\u0302g';`.
3. Inclua a palavra em `LexerValidoTest` e no vocabulário deste documento.
4. Use o token no parser. Veja a [etapa 2](etapa2-sintaxe.md#como-alterar).

Uma palavra nova deixa de poder ser usada como nome de variável. Confira se os programas de exemplo
não a usam.

**Para rejeitar uma escrita inválida com uma mensagem própria:**

1. Crie um token para ela no fim da gramática, depois das entradas válidas.
2. Defina a mensagem em `ErrosLexicos.java`.
3. Teste a mensagem, a linha e a coluna em `LexerErroTest`.

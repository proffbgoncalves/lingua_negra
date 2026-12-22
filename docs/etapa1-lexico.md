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

## UTF-8, acentos, NFC e NFD

O arquivo é lido em UTF-8. Uma letra acentuada pode ser escrita de duas formas em Unicode:

- **NFC:** um código só, como `û` (U+00FB).
- **NFD:** a letra e a marca separadas, como `u` seguido de U+0302.

As duas aparecem iguais na tela, então o lexer precisa aceitar ambas:

- `lûg`, `durbatulûk` e `búrz` têm as duas grafias escritas na gramática.
- `ID` aceita as marcas de acento (`\p{M}`), então `posição` é um identificador nas duas formas.
- O texto **não é normalizado** antes do lexer. Assim, o conteúdo das strings não muda, e a coluna
  corresponde ao arquivo original.

O lexema guarda a forma que estava no arquivo. Para comparar dois identificadores, como prevê a
seção 5, a análise de nomes (Etapa 4) deve converter os dois para NFC.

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

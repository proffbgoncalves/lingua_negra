# Mordor Arduino

Mordor é uma linguagem de programação para o Arduino Mega, com palavras inspiradas na Língua Negra
de O Senhor dos Anéis. Este repositório contém o compilador, escrito em Java com ANTLR.

Hoje o compilador lê um programa `.mrd`, monta a árvore dele e aponta erros léxicos, sintáticos e
semânticos. Se o programa estiver correto, também mostra a árvore com tipos, valores e destinos dos saltos.
**Ele ainda não gera código para a placa.**

Autores: Breno Luiz e Isaac Salles Gonçalves.

## Um programa em Mordor

Este programa pisca o LED do pino 13:

```
lûg ishi {                                // recursos da placa
    thrakat led = nazg(13) : búrz;        // saída digital no pino 13, começa em nível baixo
}

ash_durb ishi {                           // executa uma vez, ao ligar (setup)
    ash_nazg 9600;                        // inicia a serial
}

durbatulûk ishi {                         // repete para sempre (loop)
    thrak thrak_burzash burz_ash ul led;  // acende
    thrak krimp_nazg nazgum(1, 2);        // espera 1/2 segundo
    thrak thrak_burzash búrz ul led;      // apaga
    thrak krimp_nazg nazgum(1, 2);
}
```

O significado de cada palavra está no [vocabulário](docs/etapa1-lexico.md#vocabulário).

## Como executar

É preciso ter o JDK 21, o Maven e o Git.

```sh
git clone https://github.com/proffbgoncalves/lingua_negra.git
cd lingua_negra
mvn clean test
mvn -q compile exec:java "-Dexec.args=--verificar exemplos/etapa3.mrd"
```

O último comando deve mostrar `Nenhum erro encontrado.`

| Opção | O que mostra | Até onde o programa é analisado |
|---|---|---|
| `--tokens` | a lista de tokens | lexer e parser |
| `--arvore` | a árvore sintática do ANTLR | lexer e parser |
| `--ast` | a árvore abstrata (AST) | lexer, parser e AST |
| `--verificar` | os erros semânticos, ou a confirmação de que não há erros | lexer, parser, AST e semântica |
| `--anotada` | a AST com tipos, constantes, ordem de avaliação e destinos dos saltos | todas as etapas |

Todas as opções também mostram os erros léxicos e sintáticos. O código de saída é `0` se deu certo,
`1` se há erro no programa ou no arquivo e `2` se o comando foi digitado errado.

Se os acentos aparecerem errados no Windows, execute isto no PowerShell antes do Maven:

```powershell
$env:MAVEN_OPTS = "-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
```

## Como o compilador funciona

Cada etapa recebe o resultado da anterior:

```
arquivo.mrd
   │  etapa 1: lexer      separa o texto em tokens
   │  etapa 2: parser     confere a ordem dos tokens e monta a árvore sintática
   │  etapa 3: AST        guarda só o que importa em uma árvore mais simples
   │  etapa 4: semântica  confere nomes, tipos, pinos, comandos e laços
   │  etapa 5: anotação   reúne o que foi descoberto sobre cada parte do programa
   ▼
lista de erros ou programa anotado
```

Se uma etapa encontra erros, as seguintes não são executadas. Assim, um erro não gera uma série de
mensagens falsas depois dele.

Todo erro tem o mesmo formato. A linha começa em 1 e a coluna em 0:

```
arquivo:linha:coluna [fase] descrição
```

## Guia de cada etapa

Para conhecer o projeto, leia na ordem.

| Etapa | Documento | Situação |
|---|---|---|
| 0. Base do projeto | [etapa0-base.md](docs/etapa0-base.md) | pronta |
| 1. Análise léxica | [etapa1-lexico.md](docs/etapa1-lexico.md) | pronta |
| 2. Análise sintática | [etapa2-sintaxe.md](docs/etapa2-sintaxe.md) | pronta |
| 3. AST | [etapa3-ast.md](docs/etapa3-ast.md) | pronta |
| 4. Análise semântica | [etapa4-semantica.md](docs/etapa4-semantica.md) | pronta |
| 5. AST anotada | [etapa5-ast-anotada.md](docs/etapa5-ast-anotada.md) | pronta |
| Geração de código | ainda não existe | não começou |

Os documentos e os testes citam seções como "seção 23.1". Elas são do enunciado do trabalho
(*Trabalho Prático Mordor Arduino*), que não está no repositório.

## Onde fica cada coisa

| Pasta | Conteúdo |
|---|---|
| `src/main/antlr4/br/edu/mordor` | gramáticas do lexer e do parser |
| `src/main/java/br/edu/mordor` | `Main.java`, que lê a linha de comando |
| `src/main/java/br/edu/mordor/frontend` | leitura do arquivo, lexer, parser e coleta de erros |
| `src/main/java/br/edu/mordor/ast` | modelo, construção e impressão da AST |
| `src/main/java/br/edu/mordor/semantica` | verificadores semânticos e AST anotada |
| `src/test/java` | testes, nos mesmos pacotes do código |
| `src/test/resources` | programas `.mrd` usados nos testes |
| `exemplos` | programas para experimentar |
| `docs` | este guia, as árvores em SVG e as saídas registradas |
| `target` | gerada pelo Maven; não edite nem envie ao GitHub |

## Como contribuir

1. Atualize a `main` e crie uma branch com a etapa e o assunto, como `e4/testes`:

   ```sh
   git switch main
   git pull
   git switch -c e4/testes
   ```

2. Faça a mudança com testes: um programa que deve ser aceito e um que deve ser rejeitado.
3. Atualize o documento da etapa que você alterou.
4. Execute `mvn clean test`. Todos os testes precisam passar.
5. Faça commits pequenos, com o tipo no começo da mensagem: `feat:` para algo novo, `fix:` para
   correção, `test:` para testes e `docs:` para documentação.
6. Abra o pull request **para a `main`** e peça a revisão de outra pessoa. Um pull request aberto para
   outra branch não leva o código para a `main`.

### Como adicionar uma construção à linguagem

Uma palavra ou um comando novo passa por todas as etapas:

1. **Lexer:** crie o token em `MordorLexer.g4`, antes da regra `ID`.
2. **Parser:** crie ou altere a regra em `MordorParser.g4`.
3. **AST:** crie o `record` em `Ast.java` e o método `visit...` em `AstBuilder.java`.
4. **Semântica:** acrescente as regras no verificador adequado.
5. **Testes e documentação:** cubra cada etapa alterada e atualize o documento dela.

Cada documento tem uma seção "Como alterar", com os cuidados daquela etapa.

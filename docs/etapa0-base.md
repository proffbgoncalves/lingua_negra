# Etapa 0: base do projeto

Esta etapa prepara o que as outras usam: a configuração do Maven, a leitura do arquivo, a coleta dos
erros e a linha de comando. Para instalar e executar, veja o [README](../README.md#como-executar).

## Maven

O arquivo `pom.xml` define as versões e os plugins:

| Item | Versão | Para que serve |
|---|---|---|
| Java | 21 | o código usa `record` e `switch` com padrões |
| ANTLR | 4.13.2 | gera o lexer e o parser a partir das gramáticas |
| JUnit | 5.11.4 | testes |
| `exec-maven-plugin` | 3.6.3 | executa a classe `Main` com `mvn exec:java` |

A biblioteca do ANTLR e o plugin que gera o código precisam ter a **mesma versão**. Por isso, ela é
definida uma vez só, em `antlr.version`.

### Código gerado

Ao compilar, o plugin do ANTLR lê as gramáticas de `src/main/antlr4` e cria classes Java em
`target/generated-sources/antlr4`, como `MordorLexer`, `MordorParser` e `MordorParserBaseVisitor`.

- Não edite essas classes: elas são refeitas a partir da gramática.
- Se a IDE não encontrar `MordorLexer`, execute `mvn compile` e recarregue o projeto.
- O pacote `br.edu.mordor` vem da pasta em que a gramática está. Não o declare com `@header`, porque a
  linha ficaria repetida e o código gerado não compilaria.

## Classes

| Classe | Função |
|---|---|
| `Main` | lê a opção e o arquivo, chama as etapas e define o código de saída |
| `Frontend` | lê o arquivo em UTF-8 e executa o lexer e o parser |
| `ColetorErros` | recebe os erros do ANTLR e guarda cada um como `arquivo:linha:coluna [fase] mensagem` |
| `ErrosLexicos` | define a mensagem dos tokens inválidos |
| `ResultadoAnalise` | guarda a árvore sintática e as listas de erros léxicos e sintáticos |

### Frontend

O `Frontend` tem três métodos públicos:

| Método | Quando usar |
|---|---|
| `analisar(Path)` | para analisar um arquivo |
| `analisarTexto(String)` | nos testes, para analisar um programa escrito no próprio teste |
| `inspecionar(Path)` | quando também são necessários os tokens e o parser, como em `--tokens` e `--arvore` |

Ele trabalha nesta ordem:

1. Executa o lexer no arquivo inteiro.
2. Converte os identificadores para NFC e registra os tokens inválidos como erros léxicos.
3. Executa o parser.
4. Se houve erro léxico, descarta os erros sintáticos, que seriam só consequência dele.

Verifique `ResultadoAnalise.sucesso()` antes de usar a árvore. Com erros, ela pode estar incompleta.

### Main

O método `main` só chama `executar`, que devolve o código de saída em vez de encerrar o Java. Assim, os
testes podem chamar `executar` diretamente e conferir o resultado.

## Testes

```sh
mvn clean test                          # todos
mvn test "-Dtest=FrontendTest"          # uma classe
mvn test "-Dtest=Verificador*Test"      # um grupo
```

| Testes | O que cobrem |
|---|---|
| `LexerValidoTest`, `LexerErroTest` | etapa 1 |
| pacote `frontend` | frontend e etapa 2 |
| pacote `ast` | etapa 3 |
| pacote `semantica` | etapas 4 e 5 |
| `ExemplosEnunciadoTest` | os exemplos do enunciado |
| `MainAstTest`, `MainVerificarTest`, `MainAnotadaTest` | a linha de comando |

## Como alterar

**Para adicionar uma opção à linha de comando**, em `Main.java`:

1. Inclua o nome em `OPCOES` e na mensagem de uso.
2. Trate a opção em `executar`. Mostre o resultado em `System.out` e os erros em `System.err`.
3. Crie um teste como o `MainVerificarTest`, que confere o código de saída e as duas saídas.
4. Inclua a opção na tabela do README.

**Para atualizar o ANTLR**, mude `antlr.version` no `pom.xml` e execute `mvn clean test`.

# Etapa 5: AST anotada

A etapa 4 descobre o tipo de cada expressão, a declaração de cada nome e o destino de cada salto. Esta
etapa reúne tudo isso em um resultado que não muda mais, o `ProgramaAnotado`. Ele só existe para programas
sem erros e é a entrada prevista para um gerador de código.

| Classe | Função |
|---|---|
| `ProgramaAnotado` | guarda a AST e uma `Anotacao` para cada nó |
| `ImpressoraAnotada` | mostra a árvore com as anotações |

## Executar

```sh
mvn -q compile exec:java "-Dexec.args=--anotada exemplos/etapa5.mrd"
```

Se o programa tiver erros, só eles são mostrados, e o código de saída é `1`.

## Como ler a saída

Cada linha é igual à de `--ast`, com as anotações depois da barra. O exemplo tem expressões, decisões,
laços e chamadas. Estas são algumas linhas dele:

```
globais[0]: ConstanteGlobal @6:0 nome=limite | tipo=ashuk<8> constante=5
casos[0]: Caso @22:12 | destino=fim:Selecao@21:8
comandos[0]: Continuar @23:16 | destino=atualizacao:Para@20:4
comandos[1]: Atribuicao @29:8 | ordem=29:16,29:21
valor: Chamada @29:21 nome=maior | tipo=ashuk<8> declaração=9:0 ordem=29:27,29:39
direita: Conversao @30:24 | tipo=ashum<32> conversão=ashuk<8>->ashum<32>
condicao: Binaria @32:19 operador=E | tipo=LOGICO ordem=32:15,32:29 dispensa-direito-se=burzum
```

| Na saída | Em `Anotacao` | Significado |
|---|---|---|
| `tipo` | `tipo()` | tipo do nó |
| `constante` | `constante()` | valor já calculado pelo compilador |
| `declaração` | `simbolo()` | linha e coluna em que o nome foi declarado |
| `conversão` | `conversao()` | tipo de origem e tipo de destino |
| `ordem` | `ordem()` | expressões na ordem em que devem ser avaliadas, pela posição; só aparece se houver mais de uma |
| `dispensa-direito-se` | `curtoCircuito()` | valor do lado esquerdo que torna o direito desnecessário |
| `destino` | `destino()` | para onde a execução vai |

## Regras registradas

### Ordem de avaliação

- Os operandos e os argumentos são avaliados da esquerda para a direita.
- Em `v[i] = valor;`, primeiro se avalia o índice, depois o valor, e a escrita vem por último.
- Uma expressão com `constante` não precisa ser avaliada durante a execução. Por isso, a `ordem` dela é
  vazia.

### Curto-circuito

- Em `a agh b`, se `a` for `burzum`, `b` não é avaliado.
- Em `a agh_ash b`, se `a` for `ash`, `b` não é avaliado.

### Saltos e casos

| Comando | Onde está | Destino |
|---|---|---|
| `krimp_durb` | qualquer laço | `FIM` do laço |
| `thrak_durb` | `durb_gimb` ou `durb_at` | `CONDICAO` |
| `thrak_durb` | `durb_nazg` | `ATUALIZACAO`; se ela não foi escrita, segue para a condição |
| `thrak_durb` | `durb_ash` | `PROXIMA_REPETICAO` |
| fim de um `gimb_ash` | `gimbul` | `FIM` da seleção, sem entrar no caso seguinte |

O salto pertence sempre ao laço mais interno, mesmo que esteja dentro de um `gimbul`.

## Como um gerador de código usaria o resultado

```java
var analise = AnaliseSemantica.analisar(arquivo.toString(), programa);
if (analise.sucesso()) {
    var anotado = ProgramaAnotado.de(analise);
    var anotacao = anotado.anotacao(no);   // no é qualquer nó de anotado.programa()
}
```

Para cada nó, o gerador pode seguir este roteiro:

1. Se há `constante()`, escreva o valor e não gere a operação.
2. Use `tipo()` para escolher o tipo na linguagem de destino.
3. Use `simbolo().origem()` para saber qual declaração o nome representa.
4. Avalie as expressões na sequência de `ordem()`. C++ não garante a ordem dos argumentos de uma chamada,
   então pode ser preciso guardá-los antes em variáveis temporárias.
5. Se há `curtoCircuito()`, gere o lado direito de modo que ele só execute quando for necessário.
6. Use `destino()` nos saltos. Um `break` de C++ dentro de um `switch` sai do `switch`, e não do laço. Por
   isso, um `krimp_durb` dentro de `gimbul` precisa de outra solução.

As verificações que dependem da execução, como índice variável e divisão por variável, também ficam com o
gerador. A lista está na [etapa 4](etapa4-semantica.md#o-que-não-dá-para-verificar-na-compilação).

## Decisões de projeto

- **Só aceita análise completa e sem erros.** `ProgramaAnotado.de` lança uma exceção nos outros casos.
- **Nada muda depois da criação.** As anotações são copiadas da `Analise`, e as listas não aceitam
  alteração.
- **Cada anotação pertence ao objeto do nó.** Use os nós de `anotado.programa()`. Um nó de outra árvore é
  recusado, mesmo que tenha o mesmo conteúdo.

## Testes

| Classe | O que confere |
|---|---|
| `ProgramaAnotadoTest` | cada anotação, os destinos em todos os laços e se nenhum nó dos programas válidos ficou sem anotação |
| `MainAnotadaTest` | a opção `--anotada` com `exemplos/etapa5.mrd` e com programas que têm erros |

## Como alterar

**Para registrar uma informação nova:**

1. Acrescente o campo em `Anotacao` e preencha-o em `ProgramaAnotado.anotar`.
2. Mostre-o em `ImpressoraAnotada.detalhes`.
3. Teste a informação em `ProgramaAnotadoTest` e a saída em `MainAnotadaTest`.

**Se você criou um nó na AST**, veja se ele precisa de ordem de avaliação ou de destino. Um laço novo
precisa entrar em `ProgramaAnotado.continuacao`.

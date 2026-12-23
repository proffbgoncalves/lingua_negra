# Etapa 4: análise semântica

O parser confere a forma do programa. Esta etapa confere o sentido: se os nomes existem, se os tipos
combinam, se os pinos servem para o uso pedido e se os comandos podem aparecer onde estão.

## Executar

```sh
mvn -q compile exec:java "-Dexec.args=--verificar exemplos/etapa3.mrd"
```

Um programa correto mostra `Nenhum erro encontrado.` Um erro aparece assim:

```
programa.mrd:4:14 [semântica] I-RANGE Valor fora da faixa de ashuk<8>
```

`I-RANGE` é o código do erro. Todos estão na [tabela de erros](#tabela-de-erros).

## Verificadores

A classe `AnaliseSemantica` executa os cinco verificadores nesta ordem e **para no primeiro que
encontrar erros**. Um mesmo verificador pode informar vários erros.

| Ordem | Classe | O que confere |
|---|---|---|
| 1 | `ResolucaoNomes` | nomes, escopos, larguras e tamanhos dos tipos declarados |
| 2 | `VerificadorTipos` | tipos das expressões, constantes, conversões e faixas |
| 3 | `VerificadorRecursos` | pinos do Arduino Mega, PWM e serial |
| 4 | `VerificadorComandos` | atribuições, argumentos, condições, seleção e retorno |
| 5 | `VerificadorLacos` | laços, saltos, vetores, instantes globais e recursão |

A ordem importa, porque cada verificador usa o que os anteriores descobriram.

## A classe Analise

Os verificadores compartilham um objeto `Analise`, que guarda os erros e as informações de cada nó:

| Método | O que devolve |
|---|---|
| `erros()`, `sucesso()` | os erros encontrados e se não há nenhum |
| `simbolo(no)` | a declaração a que um nome ou uma chamada se refere |
| `tipo(no)` | o tipo do nó, ou `ERRO` se não foi possível descobrir |
| `constante(no)` | o valor, quando ele é conhecido na compilação |
| `destino(salto)` | o laço a que um `krimp_durb` ou `thrak_durb` pertence |

As informações são associadas ao **objeto** do nó, não ao conteúdo dele. Por isso, use a mesma AST do
começo ao fim. Se a árvore for construída de novo, as informações não serão encontradas.

Depois de uma análise sem erros, a [etapa 5](etapa5-ast-anotada.md) copia essas informações para um
resultado que não muda.

O tipo `ERRO` evita mensagens repetidas: se uma parte da expressão já tem erro, o resto não gera outro.

## Regras da linguagem

### Nomes

- Um nome só pode ser usado depois de declarado. Funções e procedimentos são exceção: podem ser
  chamados antes do ponto em que aparecem.
- Um nome visível não pode ser declarado de novo, nem em um bloco interno.
- Um nome declarado em um bloco deixa de existir no fim dele.

### Tipos

- **Não há conversão automática.** Para somar `ashuk` com `ashum`, converta um deles: `ashum(x)`.
- As larguras aceitas são 8, 16 e 32 bits. Sem largura, `ashum` tem 32 e `ashuk` tem 8.
- Um numeral inteiro assume o tipo do contexto. Em `ashuk x = 5;`, o `5` é `ashuk<8>`. Sem contexto, é
  `ashum<32>`.
- A conversão de `ashum_nazg` para inteiro descarta as casas decimais.
- Condições exigem `ashburz`. Um número não serve como condição.
- `nazgum(1, 2)` é 1/2 segundo, ou 500 ms. A divisão precisa resultar em milissegundos inteiros.
- `nazgum<gimb_nazgum>` é um instante. A diferença entre dois instantes é uma duração.
- `nazg_ul` só pode ser usado com `krimp`. Não serve como parâmetro nem como retorno.

### Constantes

Expressões com valores conhecidos são calculadas na compilação. Assim, `ashuk x = 200 + 100;` é
rejeitado, porque 300 não cabe em 8 bits. Precisam ser constantes os valores iniciais das globais e das
saídas, os valores de `krimp` e os casos de `gimbul`.

### Recursos

- Pinos digitais vão de 0 a 69 e canais analógicos, de 0 a 15.
- O canal analógico 0 é o mesmo pino físico que o digital 54, o canal 1 é o 55, e assim por diante. Um
  pino físico só pode ser usado uma vez.
- PWM só existe nos pinos de 2 a 13 e de 44 a 46.
- Saídas exigem valor inicial. Entradas não aceitam.
- Quem usa a serial precisa de `ash_nazg` como primeiro comando de `ash_durb`. As taxas aceitas são 9600,
  19200, 38400, 57600 e 115200. Com a serial em uso, os pinos 0 e 1 ficam reservados.

### Comandos e laços

- Uma função precisa retornar em todos os caminhos. Um `thrakul` dentro de um laço não conta, porque o
  laço pode não ser executado.
- `krimp_durb` e `thrak_durb` só valem dentro de um laço escrito no programa. O bloco `durbatulûk` não
  conta como laço. Dentro de um `gimbul`, eles atuam no laço que está em volta.
- Uma rotina não pode chamar a si mesma, nem por meio de outras.
- Variáveis globais do tipo instante são inicializadas no começo de `ash_durb`, logo depois de
  `ash_nazg`, se houver.

## Tabela de erros

O código começa com a letra do assunto. Os exemplos mostram só o trecho com problema.

### Nomes

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `N-NOME` | nome não declarado | `x = 1;`, sem declarar `x` |
| `N-DUP` | nome já visível | `ashuk x = 1; ashuk x = 2;` |
| `N-USO` | rotina usada como variável, ou variável chamada como rotina | `ashuk x = p;`, em que `p` é um procedimento |

### Tipos e valores

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `T-LARGURA` | largura diferente de 8, 16 e 32, ou em um tipo que não aceita largura | `ashuk<12> x = 1;` |
| `T-TIPO` | tipos diferentes | `ashuk x = ash;` |
| `T-OP` | operação que o tipo não aceita | `ashburz x = ash + ash;` |
| `T-CONV` | conversão entre tipos não numéricos | `ashuk x = ashuk(ash);` |
| `T-CONST` | valor inicial que deveria ser constante | `ashuk a = 1; ashuk b = a;`, em globais |
| `T-INICIAL` | global sem valor inicial | `ashuk a;` |
| `T-TEXTO` | texto sem `krimp`, em parâmetro ou em retorno | `nazg_ul s = "Ola";` |
| `T-VAZIO` | procedimento usado como valor | `ashuk x = p();` |
| `T-RANGE` | duração inválida ou que não resulta em milissegundos inteiros | `nazgum(1, 3)` |
| `I-RANGE` | inteiro fora da faixa do tipo | `ashuk x = 256;` |
| `I-ZERO` | divisão inteira por zero | `ashum x = 1 / 0;` |
| `F-RANGE` | número decimal grande demais | `ashum_nazg x = 1e39;` |
| `F-ZERO` | divisão decimal por zero | `ashum_nazg x = 1.0 / 0.0;` |
| `B-SHIFT` | deslocamento maior que a largura permite | `thrakuk<8>(1, 8)` |

### Instantes globais

Nos exemplos, `t` é uma global declarada com `nazgum<gimb_nazgum> t;`.

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `T-INSTANTE` | instante com valor inicial na declaração ou sem atribuição em `ash_durb` | `nazgum<gimb_nazgum> t;`, com `ash_durb` vazio |
| `T-ORDEM` | outro comando antes da atribuição do instante | `ashuk x = 1; t = gimb_nazgum;` |
| `T-LEITURA` | instante lido antes de receber valor | `t = t;` |
| `T-CHAMADA` | rotina chamada para inicializar o instante | `t = agora();` |

### Vetores

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `V-TAMANHO` | tamanho fora de 1 a 256 | `[ashuk; 300] v = [1];` |
| `V-TIPO` | elemento de outro tipo, índice não inteiro ou índice em algo que não é vetor | `[ashuk; 2] v = [1, ash];` |
| `V-LISTA` | quantidade errada de elementos, ou lista onde não se espera um vetor | `[ashuk; 3] v = [1, 2];` |
| `V-INDEX` | índice constante fora do vetor | `v[3]`, em um vetor de tamanho 3 |

### Pinos

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `P-FAIXA` | pino que não existe no Mega | `gimbat b = nazg(70);` |
| `P-BANCO` | pino digital em entrada analógica, ou o contrário | `gimbat b = nazg_ashum(0);` |
| `P-DUP` | pino físico já usado | `gimbat a = nazg(54); gimbat_ashum b = nazg_ashum(0);` |
| `P-INICIAL` | saída sem valor inicial ou entrada com valor inicial | `thrakat led = nazg(13);` |
| `P-PWM` | pino sem PWM | `thrakat_ashuk m = nazg(20): 0;` |
| `P-SERIAL` | pino 0 ou 1 com a serial em uso | `gimbat b = nazg(0);`, com `ash_nazg 9600;` |
| `P-CAP` | operação que o recurso não permite | `thrak thrak_burzash búrz ul b;`, em que `b` é uma entrada |

### Serial

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `S-INICIO` | serial usada sem `ash_nazg` | `thrak thrak_nazgul 1;` |
| `S-ORDEM` | `ash_nazg` repetido ou fora do começo de `ash_durb` | `ashuk x = 1; ash_nazg 9600;` |
| `S-TAXA` | taxa não permitida | `ash_nazg 1200;` |

### Comandos

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `C-TIPO` | valor de tipo diferente do que o comando exige | `gimb 1 ishi {}` |
| `C-ESCRITA` | alteração de constante, recurso ou nome criado com `ul` | `k = 2;`, em que `k` é `krimp` |
| `C-ARG` | quantidade errada de argumentos | `thrak p();`, em que `p` tem um parâmetro |
| `C-RETORNO` | retorno com valor em procedimento, ou sem valor em função | `thrakul 1;`, em `durbatulûk` |
| `C-CAMINHO` | função que pode terminar sem retornar | `durb ashuk f() ishi { gimb ash ishi { thrakul 1; } }` |
| `C-RECURSAO` | rotina que chama a si mesma, direta ou indiretamente | `durb durb_burz p() ishi { thrak p(); }` |
| `C-IMPRESSAO` | tipo que não pode ser impresso | `thrak thrak_nazgul gimbatul;` |
| `C-SELETOR` | seleção com valor que não é inteiro, lógico ou nível | `gimbul 1.0 ishi { gimb_ash 1.0 ishi {} }` |
| `C-CASO` | caso que não é constante | `gimb_ash x ishi {}`, em que `x` é variável |
| `C-DUP` | caso repetido, mesmo escrito de outra forma | `gimb_ash 2 ishi {} gimb_ash 0b10 ishi {}` |
| `C-INICIAL` | valor inicial de saída que não é constante | `thrakat led = nazg(3): gimb_burzash b;` |

### Laços

| Código | Motivo | Exemplo rejeitado |
|---|---|---|
| `R-SALTO` | `krimp_durb` ou `thrak_durb` fora de um laço | `krimp_durb;`, direto em `durbatulûk` |
| `R-COND` | condição que não é `ashburz` | `durb_gimb 1 ishi {}` |
| `R-TIPO` | contagem que não é inteira | `durb_ash 1.5 ishi {}` |
| `R-COUNT` | contagem negativa | `durb_ash -1 ishi {}` |

## O que não dá para verificar na compilação

O compilador só confere valores que ele conhece. Se o valor depende de uma variável, de um sensor ou da
serial, o programa é aceito, mesmo que possa falhar quando executar:

| Situação | Exemplo aceito |
|---|---|
| Índice variável fora do vetor | `v[i]` |
| Divisão por variável com valor zero | `a / b` |
| Resultado que não cabe no tipo | `a + 1`, quando `a` vale 255 |
| Deslocamento variável | `thrakuk<8>(1, n)` |
| Contagem variável negativa | `durb_ash n ishi { }` |
| Conversão de um valor que não cabe | `ashuk(n)` |

Quando existir a geração de código, essas verificações terão de ser feitas durante a execução.

## Testes

| Classe | O que confere |
|---|---|
| `ResolucaoNomesTest`, `VerificadorTiposTest`, `VerificadorRecursosTest`, `VerificadorComandosTest`, `VerificadorLacosTest` | cada verificador |
| `BaseSemanticaTest` | não tem testes; oferece os métodos `programa`, `ok` e `erro` às outras classes |
| `ProgramasSemanticosTest` | programas completos, com todos os verificadores em sequência |
| `MainVerificarTest` | a opção `--verificar`, com um erro de cada verificador |

Os programas completos ficam em `src/test/resources/semantica`, nas pastas `validos` e `invalidos`. Cada um
começa com um comentário que explica o que ele demonstra.

Para executar só os testes desta etapa:

```sh
mvn test "-Dtest=ResolucaoNomesTest,Verificador*Test,ProgramasSemanticosTest,MainVerificarTest"
```

### Programas completos

Resultado observado em `mvn clean test`: todos os testes passaram, então o resultado observado é igual ao
esperado em todas as linhas. Os programas inválidos passam pelo lexer e pelo parser e têm um único erro.

| Válido | O que demonstra | Esperado e observado |
|---|---|---|
| `01-nomes-e-escopos` | O mesmo nome pode ser usado em blocos separados, e uma rotina pode ser chamada antes de aparecer. | nenhum erro |
| `02-tipos-e-conversoes` | Larguras, conversões explícitas, operações de bits e durações. | nenhum erro |
| `03-recursos-e-serial` | Um recurso de cada capacidade, com a serial iniciada antes do uso. | nenhum erro |
| `04-rotinas` | Função com retorno em todos os caminhos e procedimento que recebe um recurso. | nenhum erro |
| `05-lacos-e-vetores` | Os quatro laços, os dois saltos e índices constantes nos limites do vetor. | nenhum erro |
| `06-instantes` | Instantes globais iniciados logo depois da serial, e a diferença entre eles como duração. | nenhum erro |

| Inválido | Motivo | Esperado e observado |
|---|---|---|
| `01-nome-nao-declarado` | A variável total não foi declarada. | 6:20 `N-NOME` |
| `02-nome-repetido` | Um bloco interno não pode declarar de novo um nome visível. | 7:8 `N-DUP` |
| `03-nome-fora-do-escopo` | A variável i só existe dentro do laço. | 6:19 `N-NOME` |
| `04-tipos-diferentes` | Não há conversão automática entre ashuk e ashum. | 7:19 `T-TIPO` |
| `05-fora-da-faixa` | 200 + 100 não cabe em ashuk, que tem 8 bits. | 5:21 `I-RANGE` |
| `06-divisao-por-zero` | O divisor é constante e vale zero. | 6:25 `I-ZERO` |
| `07-duracao-fracionada` | Um terço de segundo não resulta em milissegundos inteiros. | 5:21 `T-RANGE` |
| `08-argumentos-a-menos` | A função somar exige dois argumentos. | 8:22 `C-ARG` |
| `09-argumento-de-outro-tipo` | A função dobro recebe ashuk, e não um valor lógico. | 8:28 `C-TIPO` |
| `10-caminho-sem-retorno` | A função não retorna quando n é maior que 10. | 3:0 `C-CAMINHO` |
| `11-recursao-indireta` | As duas rotinas chamam uma à outra. | 7:10 `C-RECURSAO` |
| `12-pino-repetido` | O canal analógico 0 é o mesmo pino físico que o digital 54. | 4:23 `P-DUP` |
| `13-pino-sem-pwm` | O pino 20 não tem PWM. | 3:26 `P-PWM` |
| `14-escrita-em-entrada` | Não se escreve em um recurso de entrada. | 7:36 `P-CAP` |
| `15-serial-nao-iniciada` | A serial é usada sem ash_nazg em ash_durb. | 5:4 `S-INICIO` |
| `16-escrita-em-constante` | Uma constante não pode receber outro valor. | 6:4 `C-ESCRITA` |
| `17-caso-repetido` | 2 e 0b10 são o mesmo valor. | 8:17 `C-DUP` |
| `18-condicao-numerica` | A condição do laço precisa ser ashburz. | 6:14 `R-COND` |
| `19-salto-fora-de-laco` | O bloco durbatulûk não conta como laço para krimp_durb. | 6:8 `R-SALTO` |
| `20-indice-fora-do-vetor` | Os índices de um vetor de tamanho 3 vão de 0 a 2. | 6:22 `V-INDEX` |
| `21-lista-incompleta` | O vetor tem tamanho 3, mas a lista tem dois elementos. | 3:21 `V-LISTA` |
| `22-instante-sem-inicio` | O instante global precisa receber valor em ash_durb. | 3:0 `T-INSTANTE` |

## Como alterar

**Para adicionar uma regra:**

1. Escolha o verificador pelo assunto. Ele só pode usar informações dos anteriores.
2. Registre o erro com `a.erro(no, "X-CODIGO", "Descrição")`. O `no` define a linha e a coluna.
3. Antes de comparar um tipo, verifique se ele não é `ERRO`.
4. Teste um programa aceito e um rejeitado, usando `ok` e `erro`. Se a regra for importante para quem
   aprende a linguagem, crie também um programa completo e inclua-o em `ProgramasSemanticosTest`.
5. Inclua o código na tabela de erros.

**Para criar um verificador novo**, siga o formato dos outros, com um método `verificar(Analise)`, e
inclua-o na lista `VERIFICADORES` de `AnaliseSemantica.java`.

Para percorrer a árvore, use `Percurso.visitar`, que passa por todos os nós, ou `Percurso.filhos`, que
passa só pelos filhos diretos.

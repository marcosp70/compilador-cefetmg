# Regras semânticas e execução

O compilador preserva a gramática da Etapa 2, inclusive a precedência: `&&` está
no grupo multiplicativo, `||` no aditivo e as comparações no nível de `expression`.
Para combinar comparações, escreva `(a > 0) && (b < 10)`.

## Regras explícitas do enunciado

- As variáveis devem ser declaradas antes do uso. A instalação de um nome pelo
  léxico não conta como declaração de tipo.
- Os tipos declarados são `int`, `float` e `char`.
- A atribuição aceita tipos iguais e a conversão `int` para `float`.
- A conversão inversa e as demais atribuições entre tipos diferentes são erros.
- Divisão sempre produz `float`, inclusive entre dois inteiros.
- A linguagem diferencia maiúsculas de minúsculas; os comentários usam `{*` e `*}`.
- Entrada e saída do programa ocorrem no teclado e no monitor.

## Decisões para os pontos não detalhados no enunciado

- Há um único escopo de variáveis, pois as declarações aparecem apenas no início.
  Declarações repetidas são erros. O nome do programa não declara uma variável.
- `+`, `-`, `*`, `/` e menos unário exigem números. Operações mistas promovem
  `int` para `float`. `%` exige dois `int` e usa resto com o sinal do dividendo.
- Comparações aceitam dois números, inclusive mistos, ou dois `char`.
  Igualdade e diferença também aceitam dois resultados lógicos.
- Comparações produzem o tipo **interno** lógico. `!`, `&&`, `||` e as condições
  de `if`, `while` e `until` exigem esse tipo. Não há declaração `bool`, conversão
  de números para lógico nem atribuição de lógico a uma variável `int`.
- `&&` e `||` usam curto-circuito na execução, mas ambos os operandos são
  verificados estaticamente. Um nome não declarado no ramo não executado é erro.
- `write` não acrescenta espaço nem quebra de linha. Um lógico em `write((a<b))`
  é mostrado como `true` ou `false`.
- `read` consome **uma linha por valor**. Números usam ponto decimal e podem ter
  sinal. Para `char`, a linha deve conter exatamente um caractere ASCII, sem aspas.
  Uma linha com um espaço é uma entrada `char` válida.
- `int` usa inteiro com sinal de 64 bits; `float` usa IEEE 754 de 64 bits.
  Literais inteiros positivos devem caber até 9223372036854775807. Promoções para
  `float` podem arredondar inteiros grandes, conforme a representação binária.
- Constantes fora da faixa são erros semânticos. Overflow inteiro, resultado
  float não finito, divisão/resto por zero, entrada inválida e fim prematuro da
  entrada são erros de execução com a localização do fonte.
- Não se impõe análise estática de inicialização. Na VM, carregar uma variável
  antes de receber valor por atribuição ou `read` produz erro de execução.

Essas decisões completam os aspectos que o PDF não especifica; não são regras
textualmente atribuídas ao enunciado. A gramática não foi ampliada.

## Fluxo da implementação

`LexicalAnalyzer -> Parser -> Ast -> SemanticAnalyzer -> CodeGenerator -> ObjectCode`

O léxico completo precede a sintaxe; a sintaxe completa precede a semântica.
Cada fase para no primeiro erro. Nenhum código novo é emitido para fonte rejeitado.
O relatório usa fontes corrigidos sucessivamente para documentar os diagnósticos.
O mapa semântico associa nome, tipo e posição de memória; o mapa de tipos de
expressão usa identidade dos nós para não misturar ocorrências distintas.

## Máquina virtual

O objeto é um programa de pilha para a VM `VirtualMachine`, implementada em Java.
Ele pode ser salvo e executado em outro processo, sem fonte, parser ou árvore.
Esse é o caminho de execução **em VM** previsto no enunciado; `.lvm` não é um
arquivo de bytecode `.class` para execução direta na JVM.

O formato é texto UTF-8, descrito em [formato-lvm.md](formato-lvm.md).

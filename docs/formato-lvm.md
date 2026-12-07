# Objeto LVM 1

O arquivo começa por `LVM 1`, seguido de zero ou mais declarações `VAR`, e `CODE`.
Os campos são separados por TAB. Declarações têm a forma `VAR nome INT|FLOAT|CHAR`.
A ordem das declarações define as posições de memória, começando em zero.

Cada instrução tem os campos `endereço linha coluna operação [argumento]`.
O endereço começa em zero. Linha e coluna remetem ao programa fonte.
Argumentos são delimitados por aspas duplas, com escapes `\\`, `\"` e `\uXXXX`.
Strings, inclusive vazias, não dependem da codificação do terminal.

Exemplo (espaços abaixo representam os TABs do arquivo):

```text
LVM 1
VAR x INT
CODE
0000 1 29 PUSH_INT "2"
0001 1 27 STORE "0"
0002 1 38 LOAD "0"
0003 1 32 WRITE
0004 1 9 HALT
```

| Instrução | Efeito |
|---|---|
| `PUSH_INT`, `PUSH_FLOAT`, `PUSH_TEXT`, `PUSH_BOOL` | Empilha o argumento no tipo indicado. |
| `PUSH_CHAR` | Empilha o caractere correspondente ao código ASCII. |
| `LOAD n` / `STORE n` | Carrega / retira do topo e armazena na posição `n`. |
| `I2F` | Converte o topo de `int` para `float`. |
| `ADD SUB MUL DIV MOD` | Retira direito e esquerdo, calcula e empilha o resultado. |
| `NEG NOT` | Aplica menos unário / negação lógica ao topo. |
| `EQ NE LT LE GT GE` | Compara dois valores e empilha um lógico. |
| `JUMP n` | Salta incondicionalmente para `n`. |
| `JUMP_FALSE n` | Retira um lógico e salta para `n` se falso. |
| `READ n` | Lê uma linha e armazena o valor tipado na posição `n`. |
| `WRITE` | Retira o topo e escreve sem acrescentar separadores. |
| `HALT` | Termina; a pilha deve estar vazia. |

Os alvos de salto são remendados após a emissão dos blocos. Cada caminho de uma
expressão lógica deixa exatamente um valor na pilha, inclusive no curto-circuito.
O carregador valida cabeçalho, variáveis, instruções, operandos e faixas dos
endereços. Operações incompatíveis em objetos alterados são rejeitadas na execução.

Uma tradução típica de `f = 5 / 2` empilha cada inteiro, converte ambos com `I2F`,
executa `DIV` e armazena o resultado `float`. Já `f = 5` só precisa da promoção
imediatamente antes de `STORE`.

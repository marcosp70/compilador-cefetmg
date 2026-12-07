# Compilador CEFET-MG - Etapa 3

Analisador léxico, sintático e semântico e gerador de código para uma máquina virtual de pilha.
Trabalho de Compiladores, Engenharia de Computação, CEFET-MG, 2026/2.
Professora: Kecia Aline Marques Ferreira.

Integrantes: Marcos Paulo Santos da Silva, Arthur Bracarense e Caio Rangel.

Implementação em Java 17, sem dependências Java externas. O léxico e o parser são
codificados diretamente, sem ferramentas geradoras. Os componentes das etapas
anteriores são reutilizados; o parser agora também constrói a árvore do programa.

## Executar a entrega

Requer **Java 17 ou superior** no PATH. O JAR pronto está em `dist/compilador-etapa3.jar`.
Não é necessário instalar Python nem um compilador Java para executar esse JAR.

Na pasta do projeto:

```powershell
# Compilar: salva o objeto ao lado do fonte, com extensão .lvm.
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp

# Executar o objeto em outro processo, sem precisar do fonte.
java -jar dist/compilador-etapa3.jar --execute testes/etapa3/teste1/passo01.lvm

# Somente verificar o fonte, sem criar objeto.
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp --check

# Compilar e executar imediatamente, ou escolher o nome do objeto.
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp --run
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp -o programa.lvm
```

No primeiro exemplo, digite a altura e a base, **um valor por linha**. Para `float`, use ponto
decimal. Para `char`, digite exatamente um caractere ASCII por linha, sem aspas.
`write` não acrescenta quebra de linha nem espaço: a saída segue os literais do fonte.

Para usar uma entrada preparada no PowerShell:

```powershell
Get-Content testes/etapa3/teste1/entrada01.txt | java -jar dist/compilador-etapa3.jar --execute testes/etapa3/teste1/passo01.lvm
```

O diretório de saída indicado por `-o` deve existir. Um objeto anterior no mesmo caminho
é substituído somente após o fonte passar pelas três análises. Se uma compilação falhar,
um objeto antigo já existente não passa a representar o fonte rejeitado.

`run.bat` e `scripts/run.ps1` encaminham os argumentos à CLI da Etapa 3.
A saída contém sucesso ou erro com linha e coluna, sem listar tokens ou símbolos.

| Código de saída | Significado |
|---|---|
| 0 | Compilação/verificação ou execução concluída |
| 1 | Erro léxico, sintático ou semântico |
| 2 | Argumentos, leitura/escrita de arquivo ou formato de objeto inválido |
| 3 | Erro durante a execução do programa na VM |

## Recompilar e verificar

Requer **JDK 17 ou superior** (`java`, `javac` e `jar` no PATH) e PowerShell.

```powershell
.\scripts\build.ps1
.\scripts\test.ps1
```

A compilação usa `--release 17`. Os testes verificam os 11 casos léxicos e 60 sintáticos
herdados, mais 62 casos semânticos, de serialização e execução, incluindo curto-circuito,
laços aninhados, promoção de tipos, erros de entrada e operações inválidas.

A reprodução dos exemplos e das correções do relatório requer Python 3.9 ou superior,
sem bibliotecas adicionais:

```powershell
python scripts/generate-stage3-results.py
python scripts/generate-stage3-report.py
```

São conferidas 18 versões de fontes, 7 objetos e 12 execuções com saídas esperadas.
Os resultados gerados ficam em `resultados/etapa3/`; o LaTeX autossuficiente fica em
`relatorio-etapa3/main.tex`. Esses artefatos locais não são versionados.
O relatório descreve as classes, cada fonte/correção, a saída do compilador,
o objeto emitido, as entradas e as saídas reais da VM. Não contém o fonte do compilador.

## Linguagem e decisões de implementação

- Estrutura: `program nome begin ... end.`; declarações antes dos comandos.
- Declaração: `a, b = int;`. Tipos declarados: `int`, `float`, `char`.
- `;` separa comandos; não há separador final antes de `end`, `else` ou `until`.
- Comentário: `{* ... *}`. A linguagem diferencia maiúsculas de minúsculas.
- Variáveis exigem declaração; declarações repetidas são rejeitadas.
- Atribuição aceita tipos iguais e `int` para `float`; divisão sempre produz `float`.
- Preserva-se a precedência do enunciado: `&&` no grupo multiplicativo e `||` no aditivo.
  Escreva `(a > 0) && (b < 10)` para combinar comparações.
- Há tipo lógico interno para comparações e condições, sem declaração `bool` nem
  conversão implícita entre números e lógicos. Os operadores lógicos usam curto-circuito.
- Inteiros usam 64 bits com sinal; floats usam 64 bits IEEE 754. A VM detecta overflow,
  divisão/resto por zero, entrada inválida e uso de variável ainda sem valor.

Os pontos não definidos expressamente no PDF estão distinguidos das regras explícitas
em [docs/semantica-etapa3.md](docs/semantica-etapa3.md).
A gramática preservada está em [docs/gramatica-etapa2.md](docs/gramatica-etapa2.md).
O objeto e as instruções da VM estão em [docs/formato-lvm.md](docs/formato-lvm.md).

## Fontes dos testes da Etapa 3

Cada `passo00.lpp` parte da versão sem erros sintáticos da Etapa 2. As correções
sucessivas estão descritas no [manifesto de cenários](testes/etapa3/cenarios.json).

| Teste | Versão final | Entrada de exemplo |
|---|---|---|
| 1: retângulo | `testes/etapa3/teste1/passo01.lpp` | `entrada01.txt` da mesma pasta |
| 2: expressões numéricas | `testes/etapa3/teste2/passo03.lpp` | idem |
| 3: troca e paridade | `testes/etapa3/teste3/passo01.lpp` | idem |
| 4: seleção de candidatos | `testes/etapa3/teste4/passo02.lpp` | idem |
| 5: maior valor e repetição | `testes/etapa3/teste5/passo02.lpp` | idem |
| 6A: operadores e blocos | `testes/etapa3/teste6a/passo00.lpp` | idem |
| 6B: nomes e laços aninhados | `testes/etapa3/teste6b/passo02.lpp` | não requer entrada |

Nos Testes 1 e 6B, o manifesto também documenta pequenos ajustes de saída após o
sucesso da análise, para tornar visível o resultado pretendido; não são erros de compilação.

## Estrutura

```text
src/main/java/       lexer, símbolos, parser, AST, semântica, gerador, VM e CLI
src/test/java/       verificações executáveis sem bibliotecas externas
testes/etapa3/       fontes, entradas e manifesto de resultados esperados
docs/               gramática, regras semânticas e formato do objeto
scripts/            compilação, execução e reprodução dos resultados/relatório
dist/               JAR atual e JARs históricos das etapas anteriores
```

Os JARs `compilador-etapa1.jar` e `compilador-etapa2.jar` preservam as CLIs anteriores.
`scripts/generate-results.ps1` e `scripts/generate-report.py` são os geradores históricos
da Etapa 2. Para a etapa atual, use os scripts com `stage3` no nome.
O relatório novo pode ser importado no Overleaf e compilado com pdfLaTeX.

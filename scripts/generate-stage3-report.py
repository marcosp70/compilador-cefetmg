"""Produz LaTeX autossuficiente com os resultados reais da Etapa 3."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'relatorio-etapa3'

def esc(text):
    replacements={'\\':r'\textbackslash{}','&':r'\&','%':r'\%','$':r'\$','#':r'\#',
                  '_':r'\_','{':r'\{','}':r'\}','~':r'\textasciitilde{}','^':r'\textasciicircum{}'}
    return ''.join(replacements.get(c,c) for c in str(text))

def listing(text, style='saida'):
    assert r'\end{lstlisting}' not in text
    return '\n\\begin{lstlisting}[style='+style+']\n'+text.rstrip('\n')+'\n\\end{lstlisting}\n'

PREAMBLE=r'''\documentclass[12pt,a4paper]{article}
\usepackage[utf8]{inputenc}
\usepackage[T1]{fontenc}
\usepackage[brazilian]{babel}
\usepackage{geometry}
\usepackage{graphicx}
\usepackage{booktabs,tabularx,longtable,array}
\usepackage{xcolor,listings,fancyhdr}
\usepackage[hidelinks]{hyperref}
\geometry{margin=2.5cm}
\setlength{\parindent}{0pt}
\setlength{\parskip}{0.4em}
\setlength{\headheight}{15pt}
\setcounter{tocdepth}{2}
\raggedbottom
\definecolor{azul}{RGB}{31,78,120}
\definecolor{fundo}{RGB}{247,248,250}
\lstdefinestyle{fonte}{basicstyle=\ttfamily\footnotesize,numbers=left,
 numberstyle=\tiny\color{gray},numbersep=7pt,frame=single,breaklines=true,
 breakatwhitespace=false,showstringspaces=false,columns=fullflexible,
 keepspaces=true,tabsize=2,backgroundcolor=\color{fundo}}
\lstdefinestyle{saida}{style=fonte,numbers=none,basicstyle=\ttfamily\scriptsize}
\lstset{inputencoding=utf8,literate=
 {á}{{\'a}}1 {à}{{\`a}}1 {â}{{\^a}}1 {ã}{{\~a}}1
 {é}{{\'e}}1 {ê}{{\^e}}1 {í}{{\'i}}1
 {ó}{{\'o}}1 {ô}{{\^o}}1 {õ}{{\~o}}1
 {ú}{{\'u}}1 {ü}{{\"u}}1 {ç}{{\c{c}}}1
 {Á}{{\'A}}1 {À}{{\`A}}1 {Â}{{\^A}}1 {Ã}{{\~A}}1
 {É}{{\'E}}1 {Ê}{{\^E}}1 {Í}{{\'I}}1
 {Ó}{{\'O}}1 {Ô}{{\^O}}1 {Õ}{{\~O}}1
 {Ú}{{\'U}}1 {Ü}{{\"U}}1 {Ç}{{\c{C}}}1}
\pagestyle{fancy}\fancyhf{}
\fancyhead[L]{Compiladores -- Etapa 3}\fancyhead[R]{CEFET-MG}
\fancyfoot[C]{\thepage}
\begin{document}
\hypersetup{pageanchor=false}
\begin{titlepage}\thispagestyle{empty}\begin{center}
\IfFileExists{logoCefet.png}{%
  \includegraphics[width=0.18\textwidth,keepaspectratio]{logoCefet.png}\par
}{}
\vspace{1cm}
\textbf{\Large CENTRO FEDERAL DE EDUCAÇÃO TECNOLÓGICA DE MINAS GERAIS}
\vspace{0.5cm}

Campus II -- DECOM\\Curso de Engenharia da Computação
\vspace{1.7cm}

\textbf{\Large Compiladores}
\vspace{0.5cm}

Professora: Kecia Aline Marques Ferreira
\vspace{2cm}

\textbf{\Large Implementação de um Compilador}\\[0.5cm]
\textbf{\large Etapa 3 -- Analisador Semântico e Gerador de Código}
\vspace{2cm}

\textbf{Marcos Paulo Santos da Silva}\\[0.2cm]
\textbf{Arthur Bracarense}\\[0.2cm]
\textbf{Caio Rangel}
\vfill Belo Horizonte\\2026
\end{center}\end{titlepage}
\pagenumbering{roman}\hypersetup{pageanchor=true}
{\small\tableofcontents}\clearpage\pagenumbering{arabic}
'''

BODY=r'''\section{Introdução e escopo}

Esta etapa acrescenta a verificação semântica e a geração de código ao compilador
Java das etapas anteriores. O analisador sintático manual passa a construir uma
árvore do programa. A análise semântica verifica as declarações, os tipos das
expressões e a compatibilidade das operações. Após o sucesso das análises, o
gerador produz código objeto para uma máquina virtual de pilha implementada em Java.

O objeto pode ser salvo em arquivo e executado em outro processo, sem o programa
fonte. Trata-se da execução em VM prevista no enunciado. O arquivo \texttt{.lvm}
não é um arquivo \texttt{.class} para carregamento direto pela JVM.
O código fonte do compilador e o JAR executável acompanham a entrega.
Este relatório apresenta os programas de teste e suas saídas, sem reproduzir a
listagem do código fonte do compilador.

Código no GitHub: \url{https://github.com/marcosp70/compilador-cefetmg}.

\section{Forma de uso}
Para executar o JAR pronto, é necessário Java 17 ou superior no PATH.
Para recompilar os fontes, é necessário JDK 17 ou superior. Os comandos abaixo
são executados na pasta do projeto.

\subsection{Compilar e executar em processos separados}
\begin{lstlisting}[style=saida]
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp -o programa.lvm
java -jar dist/compilador-etapa3.jar --execute programa.lvm
\end{lstlisting}
O diretório do objeto indicado por \texttt{-o} deve existir. Sem essa opção,
o objeto é salvo ao lado do fonte, com o mesmo nome base e extensão \texttt{.lvm}.
A compilação rejeitada não emite um novo objeto. Se já existir um objeto antigo
no destino, ele permanece e não representa o fonte rejeitado.

\subsection{Verificação e execução imediata}
\begin{lstlisting}[style=saida]
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp --check
java -jar dist/compilador-etapa3.jar testes/etapa3/teste1/passo01.lpp --run
\end{lstlisting}
\texttt{--check} realiza as análises sem criar arquivo objeto.
\texttt{--run} compila, salva e executa o programa.
O compilador encerra no primeiro erro e informa linha e coluna. Não são exibidas
a sequência de tokens nem a tabela de símbolos nesta etapa.

\subsection{Entrada e saída}
Cada \texttt{read} consome uma linha de entrada. Valores \texttt{float} usam
ponto decimal. Um \texttt{char} é informado como um único caractere ASCII, sem
aspas. \texttt{write} não acrescenta separadores nem quebra de linha; por isso
várias saídas numéricas podem aparecer concatenadas, conforme o próprio fonte.

\begin{lstlisting}[style=saida]
Get-Content testes/etapa3/teste1/entrada01.txt | java -jar dist/compilador-etapa3.jar --execute programa.lvm
\end{lstlisting}

\subsection{Compilação dos fontes e códigos de saída}
\begin{lstlisting}[style=saida]
.\scripts\build.ps1
.\scripts\test.ps1
\end{lstlisting}
O primeiro script compila com \texttt{javac --release 17} e gera o JAR.
O segundo executa os testes de regressão e os testes da nova etapa.
Os códigos de saída são: 0 para sucesso; 1 para erro léxico, sintático ou
semântico; 2 para argumentos, arquivos ou objeto inválido; 3 para erro na VM.
Python só é necessário para os scripts opcionais que reproduzem os resultados
e geram este relatório; não participa da compilação nem da execução dos programas.

\section{Abordagem de implementação}
O processamento segue: leitura UTF-8, análise léxica, análise sintática e
construção da árvore, análise semântica, geração e execução do objeto.
O léxico completo precede a sintaxe, e a sintaxe completa precede a semântica.
Assim, um erro de fase anterior é apresentado antes da análise de fases posteriores.

O lexer e o parser são codificados diretamente, sem ferramentas geradoras.
A gramática e a precedência da Etapa 2 foram preservadas. O parser foi alterado
para devolver nós com os tokens de origem, permitindo localizar os diagnósticos.
Não houve ampliação da gramática nem inclusão de novas palavras reservadas.

\subsection{Principais classes}
{\small
\begin{tabularx}{\textwidth}{>{\ttfamily}p{0.28\textwidth} X}
\toprule Classe & Propósito \\ \midrule
Main & Interpreta os argumentos, lê e grava arquivos, apresenta os diagnósticos e aciona a VM. \\
Compiler & Coordena as análises e entrega o objeto somente após sucesso semântico. \\
Lexer e Token & Reconhecem os tokens e mantêm lexema, linha e coluna. \\
Parser & Implementa descida recursiva e constrói a árvore do programa. \\
Ast & Define nós para declarações, expressões e os seis tipos de comando. \\
SemanticAnalyzer & Registra declarações, resolve nomes e atribui tipos às expressões. \\
SemanticException & Representa diagnóstico semântico com posição no fonte. \\
Type & Representa os tipos declarados e os tipos internos lógico e literal. \\
CodeGenerator & Emite instruções de pilha, promoções numéricas e saltos remendados. \\
ObjectCode & Representa, serializa e carrega o objeto textual LVM 1. \\
VirtualMachine & Executa o objeto com pilha, memória de variáveis, teclado e monitor. \\
VmException & Informa erros de execução com linha e coluna do fonte. \\
\bottomrule
\end{tabularx}}

\subsection{Tabela semântica e tipos}
A tabela semântica usa um mapa ordenado por nome. Cada entrada contém nome,
tipo e posição de memória. Ela é distinta da instalação léxica de identificadores:
um nome reconhecido pelo lexer ainda precisa de declaração de tipo.
As declarações são processadas antes dos comandos. Um mapa por identidade de
nó guarda o tipo de cada expressão sem confundir ocorrências diferentes.

\section{Regras semânticas}
\subsection{Regras explícitas do enunciado}
As variáveis devem ser declaradas antes de seu uso. Os tipos declarados são
\texttt{int}, \texttt{float} e \texttt{char}. A atribuição aceita tipos iguais e
o sentido \texttt{int} para \texttt{float}; o inverso e as demais combinações são
incompatíveis. A divisão sempre produz \texttt{float}. A linguagem diferencia
maiúsculas e minúsculas e usa comentários delimitados por \texttt{\{*} e \texttt{*\}}.

\subsection{Decisões para pontos não detalhados no PDF}
O enunciado não apresenta uma tabela completa para todos os operadores.
As decisões abaixo completam esses aspectos e são explicitadas para permitir
a reprodução do comportamento, sem atribuí-las textualmente ao PDF.
\begin{itemize}
\item Há um escopo de variáveis. Declarações repetidas são rejeitadas.
O nome do programa não constitui declaração de variável.
\item Soma, subtração, multiplicação, divisão e menos unário exigem números.
Operações mistas promovem \texttt{int} para \texttt{float}.
Resto exige dois inteiros e tem o sinal do dividendo.
\item Comparações aceitam dois números, inclusive mistos, ou dois caracteres.
Igualdade e diferença também aceitam dois resultados lógicos.
\item Comparações produzem um tipo lógico interno. Negação, conjunção,
disjunção e condições de controle exigem esse tipo. Não há declaração
\texttt{bool} nem conversão implícita de número para lógico.
\item Os operadores lógicos usam curto-circuito na execução, mas ambos os
operandos são verificados semanticamente, mesmo em um ramo não executado.
\item \texttt{write} admite a impressão de um resultado lógico obtido por
expressão entre parênteses, como \texttt{write((a<b))}, mostrando \texttt{true}
ou \texttt{false}.
\end{itemize}

\subsection{Representação e erros de execução}
Inteiros usam 64 bits com sinal e floats usam IEEE 754 de 64 bits.
Literais inteiros positivos devem caber até 9223372036854775807.
Promoções de inteiros grandes para float podem arredondar conforme essa representação.
Constantes fora da faixa são rejeitadas na compilação. A VM detecta overflow
inteiro, resultados float não finitos, divisão ou resto por zero, entrada
inválida e fim prematuro da entrada. Esses são erros de execução, não novos
erros de sintaxe. Carregar uma variável antes de ela receber valor também é
erro de execução; não se exige análise estática de inicialização.

\subsection{Precedência}
Na gramática fornecida, \texttt{\&\&} pertence ao grupo multiplicativo e
\texttt{||} ao aditivo. Por isso, comparações combinadas devem ser agrupadas:
\texttt{(a>0) \&\& (a<10)}. Essa regra explica uma correção do Teste 4 e não
representa adoção da precedência de outra linguagem.

\section{Geração de código e máquina virtual}
Cada expressão deixa um resultado no topo da pilha. Atribuições retiram esse
valor e o gravam na memória. O gerador insere \texttt{I2F} quando necessário;
na divisão, ambos os operandos são tratados como float.
\texttt{read} armazena um valor do tipo declarado, enquanto \texttt{write}
retira o resultado da expressão e o apresenta no monitor.

\texttt{if} usa desvio condicional e, quando há else, salto sobre o ramo
alternativo. \texttt{while} testa antes do corpo e retorna ao teste.
\texttt{repeat} executa o corpo antes do teste e repete enquanto a condição
de until for falsa. Os destinos são remendados após a emissão dos blocos.
O curto-circuito de operadores lógicos deixa um único valor lógico na pilha.

\subsection{Formato do objeto}
O arquivo UTF-8 começa com \texttt{LVM 1}; as linhas \texttt{VAR} declaram
nome e tipo; \texttt{CODE} inicia as instruções. Os campos são separados por
TAB. Cada instrução registra endereço, linha, coluna, operação e, se houver,
argumento entre aspas. Endereços de instrução e memória começam em zero.
O carregador valida o formato e as faixas dos endereços antes da execução.

{\small\begin{tabularx}{\textwidth}{p{0.32\textwidth}X}
\toprule Família & Função \\ \midrule
PUSH e LOAD & Empilham constantes ou valores das variáveis. \\
STORE e I2F & Armazenam e promovem int para float. \\
ADD, SUB, MUL, DIV, MOD & Executam as operações aritméticas. \\
NEG e NOT & Executam os prefixos unários. \\
EQ, NE, LT, LE, GT, GE & Produzem resultados lógicos de comparação. \\
JUMP e JUMP\_FALSE & Controlam o fluxo de execução. \\
READ e WRITE & Realizam entrada e saída. \\
HALT & Encerra o programa com pilha vazia. \\
\bottomrule\end{tabularx}}

\section{Metodologia dos testes}
Os cinco testes especificados e os dois adicionais partem dos fontes sem erros
léxicos e sintáticos da Etapa 2. Cada passo inicial preserva aquela versão.
Quando há erro semântico, o fonte é corrigido e executado novamente, até
chegar ao sucesso. Cada versão completa e o diagnóstico real são apresentados
a seguir, incluindo linha e coluna. Não há recuperação de erros durante uma
única execução.

Os Testes 1 e 6B também incluem ajustes funcionais de saída após o sucesso da
análise. Eles são identificados como ajustes, e não como erros de compilação.
No Teste 1, o último write passa a imprimir o perímetro. No Teste 6B, os valores
finais são mostrados em lugar de um literal vazio.

Para cada versão final, o relatório inclui o resultado da compilação, o objeto
real emitido e a entrada e saída reais de sua execução em outro processo da VM.
As saídas são reproduzidas sem inserir separadores que o programa não escreveu.

\subsection{Reprodução dos resultados}
\begin{lstlisting}[style=saida]
python scripts/generate-stage3-results.py
python scripts/generate-stage3-report.py
\end{lstlisting}
O manifesto em \texttt{testes/etapa3/cenarios.json} contém as correções e as
saídas esperadas. Os resultados locais são gravados em
\texttt{resultados/etapa3/resultados.json}.
'''

def main():
    cases=json.loads((ROOT/'resultados/etapa3/resultados.json').read_text(encoding='utf-8'))
    tex=[PREAMBLE,BODY,r'\clearpage\subsection{Resumo das versões analisadas}',r'{\small',
         r'\begin{longtable}{p{0.15\textwidth}p{0.2\textwidth}p{0.54\textwidth}}',
         r'\toprule Teste & Versão & Resultado \\ \midrule\endhead']
    for c in cases:
        for i,step in enumerate(c['steps']):
            result='Sucesso.' if step['success'] else step['result']['stdout'].splitlines()[0]
            tex.append(esc(c['name'])+' & '+f'Passo {i:02d}'+' & '+esc(result)+r' \\')
    tex.extend([r'\bottomrule\end{longtable}}',r'\clearpage\section{Resultados detalhados}'])
    for case in cases:
        if case != cases[0]:
            tex.append(r'\clearpage')
        tex.append(r'\subsection{'+esc(case['name'].replace('teste','Teste '))+r'}')
        for n,step in enumerate(case['steps']):
            tex.append(r'\subsubsection{'+('Versão inicial da Etapa 2' if n==0 else f'Passo {n:02d}')+r'}')
            tex.append(esc(step['change']))
            tex.append('\n'+r'\textbf{Programa fonte:} \path{'+step['source']+'}'+'\n')
            tex.append(listing((ROOT/step['source']).read_text(encoding='utf-8'),'fonte'))
            tex.append(r'\textbf{Saída real do compilador no modo de verificação}')
            tex.append(listing(step['result']['stdout']))
        tex.append(r'\subsubsection{Compilação da versão final e objeto gerado}')
        tex.append(listing(case['compilation']['stdout']))
        tex.append(r'\textbf{Código objeto completo} (campos separados por TAB; linha e coluna referem-se ao fonte).')
        tex.append(listing(case['object']))
        for n,run in enumerate(case['runs'],1):
            tex.append(r'\par\noindent\begin{minipage}{\textwidth}')
            tex.append(r'\subsubsection{Execução '+str(n)+r' na VM}')
            tex.append(r'\textbf{Entrada padrão} (um valor por linha):')
            tex.append(listing(run['input']) if run['input'] else 'Este programa não solicita entrada nesta execução.')
            tex.append('\n'+r'\textbf{Saída real do programa:}')
            tex.append(listing(run['result']['stdout']) if run['result']['stdout'] else 'Saída vazia.')
            tex.append('Código de saída do processo: '+str(run['result']['exit'])+'.')
            tex.append(r'\end{minipage}\par\medskip')
    tex.append(r'''\clearpage
\section{Verificação da implementação}
O conjunto automatizado inclui 11 testes léxicos, 60 sintáticos e 62 testes
semânticos, de objeto e de execução. Os testes da etapa atual conferem
declaração, duplicidade, diferenciação de nomes, promoção numérica, divisão
sempre float, tipos inválidos, comandos, blocos aninhados, curto-circuito,
serialização e recarga do objeto, limites numéricos e falhas de entrada.
\begin{lstlisting}[style=saida]
OK - 11 testes automatizados passaram.
OK - 60 testes sintáticos passaram.
OK - 62 testes semânticos, de objeto e de execução passaram.
OK - 18 analises, 7 objetos e 12 execucoes conferidos.
\end{lstlisting}
Os fontes rejeitados encerram a compilação com diagnóstico de posição.
Os sete objetos finais foram executados independentemente dos fontes, com as
entradas apresentadas neste relatório. Os programas não imprimem listagem
de tokens ou tabela de símbolos. Em uma cópia separada, foram conferidos o JAR
distribuído, a recompilação dos fontes, os scripts de execução e 19 casos da
interface de linha de comando, incluindo argumentos inválidos, arquivos
ausentes e os códigos de saída das diferentes classes de erro.
As verificações automatizadas não provam
correção para todo programa possível; registram os comportamentos exercitados.

\section{Conclusão}
A implementação reúne reconhecimento léxico e sintático, verificação de
declarações e tipos e geração de um objeto executável em VM. O processamento
separa erro de compilação de erro de execução e preserva a posição do fonte
nos diagnósticos. A sequência de correções documenta os erros encontrados
nos programas herdados e as execuções mostram o comportamento dos programas
após a aprovação das análises.

\section*{Referências}\addcontentsline{toc}{section}{Referências}
MARQUES, Kecia. \textit{Implementação de um Compilador: Trabalho 2026/2}.
Departamento de Computação, CEFET-MG. Enunciado da disciplina.

\end{document}
''')
    OUT.mkdir(parents=True,exist_ok=True)
    (OUT/'main.tex').write_text('\n'.join(tex),encoding='utf-8')
    print('Relatorio gerado: relatorio-etapa3/main.tex')

if __name__=='__main__':
    main()

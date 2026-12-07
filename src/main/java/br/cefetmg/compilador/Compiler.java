package br.cefetmg.compilador;

import br.cefetmg.compilador.codegen.CodeGenerator;
import br.cefetmg.compilador.codegen.ObjectCode;
import br.cefetmg.compilador.parser.Parser;
import br.cefetmg.compilador.semantic.SemanticAnalyzer;

public final class Compiler {
    public ObjectCode compile(String source) {
        AnalysisResult lexical = new LexicalAnalyzer().analyze(source, false);
        if (!lexical.isSuccess()) { throw lexical.getErrors().get(0); }
        return new CodeGenerator(new SemanticAnalyzer().analyze(new Parser(lexical.getTokens()).parseProgram())).generate();
    }
}

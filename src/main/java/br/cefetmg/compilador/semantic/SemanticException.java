package br.cefetmg.compilador.semantic;

import br.cefetmg.compilador.lexer.Token;

public class SemanticException extends RuntimeException {
    private final Token token;
    public SemanticException(Token token, String message) { super(message); this.token = token; }
    public int getLine() { return token.getLine(); }
    public int getColumn() { return token.getColumn(); }
    public String format() { return "Erro semântico na linha " + getLine() + ", coluna " + getColumn() + ": " + getMessage(); }
}

package br.cefetmg.compilador.ast;

import br.cefetmg.compilador.lexer.Token;
import java.util.List;

/** Árvore produzida pelo parser manual. Tokens mantêm a localização no fonte. */
public final class Ast {
    private Ast() { }
    public interface Node { Token token(); }
    public interface Expr extends Node { }
    public interface Stmt extends Node { }
    public record Program(Token token, List<Decl> declarations, List<Stmt> statements) implements Node { }
    public record Decl(Token token, List<Token> names, Token type) implements Node { }
    public record Name(Token token) implements Expr { }
    public record Constant(Token token) implements Expr { }
    public record Unary(Token token, Expr operand) implements Expr { }
    public record Binary(Token token, Expr left, Expr right) implements Expr { }
    public record Assign(Token token, Expr value) implements Stmt { }
    public record Read(Token token, Token name) implements Stmt { }
    public record Write(Token token, Expr value) implements Stmt { }
    public record If(Token token, Expr condition, List<Stmt> yes, List<Stmt> no) implements Stmt { }
    public record While(Token token, Expr condition, List<Stmt> body) implements Stmt { }
    public record Repeat(Token token, List<Stmt> body, Expr condition) implements Stmt { }
}

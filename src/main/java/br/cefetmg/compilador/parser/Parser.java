package br.cefetmg.compilador.parser;

import br.cefetmg.compilador.ast.Ast;
import br.cefetmg.compilador.lexer.Token;
import br.cefetmg.compilador.lexer.TokenType;
import java.util.ArrayList;
import java.util.List;
import static br.cefetmg.compilador.lexer.TokenType.*;

/** Descida recursiva manual; preserva a gramática e a precedência da Etapa 2. */
public class Parser {
    private final List<Token> tokens;
    private int position;
    public Parser(List<Token> tokens) {
        if (tokens == null || tokens.isEmpty() || tokens.get(tokens.size() - 1).getType() != EOF) {
            throw new IllegalArgumentException("A entrada do parser deve terminar em EOF.");
        }
        this.tokens = tokens;
    }
    public void parse() { parseProgram(); }
    public Ast.Program parseProgram() {
        expect(PROGRAM, "'program'");
        Token name = expect(IDENTIFIER, "identificador do programa");
        expect(BEGIN, "'begin' antes das declarações e comandos");
        List<Ast.Decl> declarations = new ArrayList<>();
        while (startsDeclaration()) {
            declarations.add(declaration()); expect(SEMICOLON, "';' após declaração");
        }
        List<Ast.Stmt> statements = statementList();
        expect(END, "'end' do programa"); expect(DOT, "'.' após 'end'"); expect(EOF, "fim de arquivo após '.'");
        return new Ast.Program(name, List.copyOf(declarations), statements);
    }
    private boolean startsDeclaration() {
        return at(IDENTIFIER) && (look(1) == COMMA || (look(1) == ASSIGN && isType(look(2))));
    }
    private Ast.Decl declaration() {
        List<Token> names = new ArrayList<>(); names.add(expect(IDENTIFIER, "identificador na declaração"));
        while (accept(COMMA)) { names.add(expect(IDENTIFIER, "identificador após ','")); }
        expect(ASSIGN, "'=' na declaração");
        if (!isType(look(0))) { throw error("tipo 'int', 'float' ou 'char'"); }
        Token type = current(); advance();
        return new Ast.Decl(names.get(0), List.copyOf(names), type);
    }
    private List<Ast.Stmt> statementList() {
        List<Ast.Stmt> statements = new ArrayList<>(); statements.add(statement());
        while (accept(SEMICOLON)) { statements.add(statement()); }
        return List.copyOf(statements);
    }
    private Ast.Stmt statement() {
        Token start = current();
        if (accept(IDENTIFIER)) {
            expect(ASSIGN, "'=' na atribuição"); return new Ast.Assign(start, simpleExpression());
        }
        if (accept(IF)) {
            Ast.Expr condition = expression(); expect(THEN, "'then'");
            List<Ast.Stmt> yes = statementList();
            List<Ast.Stmt> no = accept(ELSE) ? statementList() : List.of();
            expect(END, "'end' do if"); return new Ast.If(start, condition, yes, no);
        }
        if (accept(WHILE)) {
            Ast.Expr condition = expression(); expect(DO, "'do'");
            List<Ast.Stmt> body = statementList(); expect(END, "'end' do while");
            return new Ast.While(start, condition, body);
        }
        if (accept(REPEAT)) {
            List<Ast.Stmt> body = statementList(); expect(UNTIL, "'until'");
            return new Ast.Repeat(start, body, expression());
        }
        if (accept(READ)) {
            expect(LEFT_PAREN, "'(' após 'read'"); Token name = expect(IDENTIFIER, "identificador em read");
            expect(RIGHT_PAREN, "')' após identificador"); return new Ast.Read(start, name);
        }
        if (accept(WRITE)) {
            expect(LEFT_PAREN, "'(' após 'write'"); Ast.Expr value;
            if (at(LITERAL)) { value = new Ast.Constant(current()); advance(); } else { value = simpleExpression(); }
            expect(RIGHT_PAREN, "')' após argumento de write"); return new Ast.Write(start, value);
        }
        throw error("comando (atribuição, if, while, repeat, read ou write)");
    }
    private Ast.Expr expression() {
        Ast.Expr result = simpleExpression();
        if (isRelational(look(0))) { Token op = current(); advance(); result = new Ast.Binary(op, result, simpleExpression()); }
        return result;
    }
    private Ast.Expr simpleExpression() {
        Ast.Expr result = term();
        while (at(PLUS) || at(MINUS) || at(OR)) { Token op = current(); advance(); result = new Ast.Binary(op, result, term()); }
        return result;
    }
    private Ast.Expr term() {
        Ast.Expr result = factorA();
        while (at(MULTIPLY) || at(DIVIDE) || at(MODULO) || at(AND)) { Token op = current(); advance(); result = new Ast.Binary(op, result, factorA()); }
        return result;
    }
    private Ast.Expr factorA() {
        if (at(NOT) || at(MINUS)) { Token op = current(); advance(); return new Ast.Unary(op, factor()); }
        return factor();
    }
    private Ast.Expr factor() {
        Token token = current();
        if (accept(IDENTIFIER)) { return new Ast.Name(token); }
        if (accept(INTEGER_CONST) || accept(FLOAT_CONST) || accept(CHAR_CONST)) { return new Ast.Constant(token); }
        if (accept(LEFT_PAREN)) { Ast.Expr result = expression(); expect(RIGHT_PAREN, "')' na expressão"); return result; }
        throw error("identificador, constante ou '('");
    }
    private boolean isType(TokenType type) { return type == INT || type == FLOAT || type == CHAR; }
    private boolean isRelational(TokenType type) {
        return type == EQUAL || type == GREATER || type == GREATER_EQUAL || type == LESS || type == LESS_EQUAL || type == NOT_EQUAL;
    }
    private Token current() { return tokens.get(position); }
    private TokenType look(int offset) { return tokens.get(Math.min(position + offset, tokens.size() - 1)).getType(); }
    private boolean at(TokenType type) { return look(0) == type; }
    private void advance() { if (position < tokens.size() - 1) { position++; } }
    private boolean accept(TokenType type) { if (!at(type)) { return false; } advance(); return true; }
    private Token expect(TokenType type, String expected) { Token token = current(); if (!accept(type)) { throw error(expected); } return token; }
    private SyntaxException error(String expected) { return new SyntaxException(expected, current()); }
}

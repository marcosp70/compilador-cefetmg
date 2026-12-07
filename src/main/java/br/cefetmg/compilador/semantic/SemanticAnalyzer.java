package br.cefetmg.compilador.semantic;

import br.cefetmg.compilador.ast.Ast;
import br.cefetmg.compilador.lexer.Token;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static br.cefetmg.compilador.semantic.Type.*;

/** Verifica a árvore completa antes de permitir geração de código. */
public final class SemanticAnalyzer {
    public record Variable(String name, Type type, int slot) { }
    public record Checked(Ast.Program program, Map<String, Variable> variables, Map<Ast.Expr, Type> types) { }
    private final Map<String, Variable> variables = new LinkedHashMap<>();
    private final Map<Ast.Expr, Type> types = new IdentityHashMap<>();
    public Checked analyze(Ast.Program program) {
        variables.clear(); types.clear();
        for (Ast.Decl decl : program.declarations()) {
            Type type = switch (decl.type().getType()) {
                case INT -> INT; case FLOAT -> FLOAT; case CHAR -> CHAR;
                default -> throw new IllegalStateException("Tipo de declaração inválido.");
            };
            for (Token name : decl.names()) {
                if (variables.containsKey(name.getLexeme())) { fail(name, "variável '" + name.getLexeme() + "' já declarada"); }
                variables.put(name.getLexeme(), new Variable(name.getLexeme(), type, variables.size()));
            }
        }
        statements(program.statements());
        return new Checked(program, java.util.Collections.unmodifiableMap(new LinkedHashMap<>(variables)),
                java.util.Collections.unmodifiableMap(new IdentityHashMap<>(types)));
    }
    private Variable variable(Token name) {
        Variable result = variables.get(name.getLexeme());
        if (result == null) { fail(name, "variável '" + name.getLexeme() + "' não declarada"); }
        return result;
    }
    private void statements(List<Ast.Stmt> statements) {
        for (Ast.Stmt stmt : statements) {
            if (stmt instanceof Ast.Assign s) {
                Type target = variable(s.token()).type(), source = expression(s.value());
                if (target != source && !(target == FLOAT && source == INT)) {
                    fail(s.token(), "atribuição incompatível: '" + s.token().getLexeme() + "' é " + target + " e a expressão é " + source);
                }
            } else if (stmt instanceof Ast.Read s) { variable(s.name()); }
            else if (stmt instanceof Ast.Write s) { expression(s.value()); }
            else if (stmt instanceof Ast.If s) { condition(s.condition()); statements(s.yes()); statements(s.no()); }
            else if (stmt instanceof Ast.While s) { condition(s.condition()); statements(s.body()); }
            else if (stmt instanceof Ast.Repeat s) { statements(s.body()); condition(s.condition()); }
            else { throw new IllegalStateException("Comando desconhecido."); }
        }
    }
    private void condition(Ast.Expr expr) {
        if (expression(expr) != BOOL) { fail(expr.token(), "condição deve ter resultado lógico (use uma comparação)"); }
    }
    private Type expression(Ast.Expr expr) {
        Type type;
        if (expr instanceof Ast.Name e) { type = variable(e.token()).type(); }
        else if (expr instanceof Ast.Constant e) {
            type = switch (e.token().getType()) {
                case INTEGER_CONST -> INT; case FLOAT_CONST -> FLOAT; case CHAR_CONST -> CHAR; case LITERAL -> TEXT;
                default -> throw new IllegalStateException("Constante inválida.");
            };
            try {
                if (type == INT) { Long.parseLong(e.token().getLexeme()); }
                if (type == FLOAT && !Double.isFinite(Double.parseDouble(e.token().getLexeme()))) { throw new NumberFormatException(); }
            } catch (NumberFormatException ex) { fail(e.token(), "constante fora da faixa representável de " + type); }
        } else if (expr instanceof Ast.Unary e) {
            Type operand = expression(e.operand());
            if (e.token().getType() == br.cefetmg.compilador.lexer.TokenType.NOT) {
                require(operand == BOOL, e.token(), "'!' exige operando lógico"); type = BOOL;
            } else { require(operand.numeric(), e.token(), "'-' unário exige operando numérico"); type = operand; }
        } else if (expr instanceof Ast.Binary e) {
            Type left = expression(e.left()), right = expression(e.right());
            type = switch (e.token().getType()) {
                case PLUS, MINUS, MULTIPLY, DIVIDE -> {
                    require(left.numeric() && right.numeric(), e.token(), "operador '" + e.token().getLexeme() + "' exige operandos numéricos");
                    yield e.token().getType() == br.cefetmg.compilador.lexer.TokenType.DIVIDE || left == FLOAT || right == FLOAT ? FLOAT : INT;
                }
                case MODULO -> { require(left == INT && right == INT, e.token(), "'%' exige dois operandos int"); yield INT; }
                case AND, OR -> { require(left == BOOL && right == BOOL, e.token(), "operador '" + e.token().getLexeme() + "' exige operandos lógicos; agrupe as comparações com parênteses"); yield BOOL; }
                case EQUAL, NOT_EQUAL -> {
                    require((left.numeric() && right.numeric()) || (left == right && (left == CHAR || left == BOOL)), e.token(), "comparação entre tipos incompatíveis: " + left + " e " + right); yield BOOL;
                }
                case GREATER, GREATER_EQUAL, LESS, LESS_EQUAL -> {
                    require((left.numeric() && right.numeric()) || (left == CHAR && right == CHAR), e.token(), "comparação entre tipos incompatíveis: " + left + " e " + right); yield BOOL;
                }
                default -> throw new IllegalStateException("Operador desconhecido.");
            };
        } else { throw new IllegalStateException("Expressão desconhecida."); }
        types.put(expr, type); return type;
    }
    private void require(boolean valid, Token token, String message) { if (!valid) { fail(token, message); } }
    private void fail(Token token, String message) { throw new SemanticException(token, message); }
}

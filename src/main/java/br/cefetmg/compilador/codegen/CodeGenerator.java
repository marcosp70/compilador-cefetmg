package br.cefetmg.compilador.codegen;

import br.cefetmg.compilador.ast.Ast;
import br.cefetmg.compilador.lexer.Token;
import br.cefetmg.compilador.lexer.TokenType;
import br.cefetmg.compilador.semantic.SemanticAnalyzer.Checked;
import br.cefetmg.compilador.semantic.Type;
import java.util.ArrayList;
import java.util.List;
import static br.cefetmg.compilador.codegen.ObjectCode.*;
import static br.cefetmg.compilador.codegen.ObjectCode.Op.*;

/** Emissão para máquina de pilha, com remendo de saltos e curto-circuito lógico. */
public final class CodeGenerator {
    private final Checked checked;
    private final List<Instruction> code = new ArrayList<>();
    public CodeGenerator(Checked checked) { this.checked = checked; }
    public ObjectCode generate() {
        code.clear(); statements(checked.program().statements()); emit(HALT, null, checked.program().token());
        List<Slot> slots = checked.variables().values().stream().map(v -> new Slot(v.name(), v.type())).toList();
        return new ObjectCode(slots, code);
    }
    private int emit(Op op, String arg, Token token) {
        code.add(new Instruction(op, arg, token.getLine(), token.getColumn())); return code.size() - 1;
    }
    private void patch(int instruction, int target) {
        Instruction old = code.get(instruction);
        code.set(instruction, new Instruction(old.op(), Integer.toString(target), old.line(), old.column()));
    }
    private String slot(Token name) { return Integer.toString(checked.variables().get(name.getLexeme()).slot()); }
    private void statements(List<Ast.Stmt> statements) {
        for (Ast.Stmt stmt : statements) {
            if (stmt instanceof Ast.Assign s) {
                expression(s.value());
                if (checked.variables().get(s.token().getLexeme()).type() == Type.FLOAT && checked.types().get(s.value()) == Type.INT) { emit(I2F, null, s.token()); }
                emit(STORE, slot(s.token()), s.token());
            } else if (stmt instanceof Ast.Read s) { emit(READ, slot(s.name()), s.name()); }
            else if (stmt instanceof Ast.Write s) { expression(s.value()); emit(WRITE, null, s.token()); }
            else if (stmt instanceof Ast.If s) {
                expression(s.condition()); int no = emit(JUMP_FALSE, null, s.token()); statements(s.yes());
                if (s.no().isEmpty()) { patch(no, code.size()); }
                else { int end = emit(JUMP, null, s.token()); patch(no, code.size()); statements(s.no()); patch(end, code.size()); }
            } else if (stmt instanceof Ast.While s) {
                int start = code.size(); expression(s.condition()); int end = emit(JUMP_FALSE, null, s.token());
                statements(s.body()); emit(JUMP, Integer.toString(start), s.token()); patch(end, code.size());
            } else if (stmt instanceof Ast.Repeat s) {
                int start = code.size(); statements(s.body()); expression(s.condition()); emit(JUMP_FALSE, Integer.toString(start), s.token());
            }
        }
    }
    private void expression(Ast.Expr expr) {
        if (expr instanceof Ast.Name e) { emit(LOAD, slot(e.token()), e.token()); }
        else if (expr instanceof Ast.Constant e) {
            Op op = switch (e.token().getType()) { case INTEGER_CONST -> PUSH_INT; case FLOAT_CONST -> PUSH_FLOAT; case CHAR_CONST -> PUSH_CHAR; case LITERAL -> PUSH_TEXT; default -> throw new IllegalStateException(); };
            String arg = op == PUSH_CHAR ? Integer.toString(e.token().getLexeme().charAt(0)) : e.token().getLexeme();
            emit(op, arg, e.token());
        } else if (expr instanceof Ast.Unary e) { expression(e.operand()); emit(e.token().getType() == TokenType.NOT ? NOT : NEG, null, e.token()); }
        else if (expr instanceof Ast.Binary e) {
            if (e.token().getType() == TokenType.AND || e.token().getType() == TokenType.OR) { logical(e); return; }
            Type left = checked.types().get(e.left()), right = checked.types().get(e.right());
            boolean floating = left.numeric() && right.numeric() && (left == Type.FLOAT || right == Type.FLOAT || e.token().getType() == TokenType.DIVIDE);
            expression(e.left()); if (floating && left == Type.INT) { emit(I2F, null, e.token()); }
            expression(e.right()); if (floating && right == Type.INT) { emit(I2F, null, e.token()); }
            Op op = switch (e.token().getType()) {
                case PLUS -> ADD; case MINUS -> SUB; case MULTIPLY -> MUL; case DIVIDE -> DIV; case MODULO -> MOD;
                case EQUAL -> EQ; case NOT_EQUAL -> NE; case LESS -> LT; case LESS_EQUAL -> LE; case GREATER -> GT; case GREATER_EQUAL -> GE;
                default -> throw new IllegalStateException();
            };
            emit(op, null, e.token());
        }
    }
    private void logical(Ast.Binary e) {
        expression(e.left()); int branch = emit(JUMP_FALSE, null, e.token());
        if (e.token().getType() == TokenType.AND) {
            expression(e.right()); int end = emit(JUMP, null, e.token());
            patch(branch, code.size()); emit(PUSH_BOOL, "false", e.token()); patch(end, code.size());
        } else {
            emit(PUSH_BOOL, "true", e.token()); int end = emit(JUMP, null, e.token());
            patch(branch, code.size()); expression(e.right()); patch(end, code.size());
        }
    }
}

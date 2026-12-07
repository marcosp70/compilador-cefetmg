package br.cefetmg.compilador.vm;

import br.cefetmg.compilador.codegen.ObjectCode;
import br.cefetmg.compilador.codegen.ObjectCode.Instruction;
import br.cefetmg.compilador.semantic.Type;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.Deque;

/** Executa somente o objeto: não consulta o fonte nem a AST. */
public final class VirtualMachine {
    public void execute(ObjectCode program, Reader input, PrintStream output) {
        execute(program, input, output, Long.MAX_VALUE);
    }
    public void execute(ObjectCode program, Reader input, PrintStream output, long maxSteps) {
        BufferedReader reader = new BufferedReader(input);
        Object[] locals = new Object[program.slots().size()];
        Deque<Object> stack = new ArrayDeque<>(); int pc = 0; long steps = 0;
        while (pc >= 0 && pc < program.instructions().size()) {
            Instruction ins = program.instructions().get(pc++);
            try {
                if (++steps > maxSteps) { throw new IllegalStateException("limite de instruções atingido"); }
                switch (ins.op()) {
                    case PUSH_INT -> stack.push(Long.parseLong(ins.argument()));
                    case PUSH_FLOAT -> stack.push(Double.parseDouble(ins.argument()));
                    case PUSH_CHAR -> stack.push((char)Integer.parseInt(ins.argument()));
                    case PUSH_TEXT -> stack.push(ins.argument());
                    case PUSH_BOOL -> stack.push(Boolean.parseBoolean(ins.argument()));
                    case LOAD -> {
                        int slot = Integer.parseInt(ins.argument());
                        if (locals[slot] == null) { throw new IllegalStateException("variável '" + program.slots().get(slot).name() + "' usada sem valor inicializado"); }
                        stack.push(locals[slot]);
                    }
                    case STORE -> {
                        int slot = Integer.parseInt(ins.argument()); Object value = stack.pop();
                        if (!matches(program.slots().get(slot).type(), value)) { throw new IllegalStateException("STORE com tipo incompatível"); }
                        locals[slot] = value;
                    }
                    case READ -> {
                        int slot = Integer.parseInt(ins.argument()); String line = reader.readLine();
                        if (line == null) { throw new IllegalStateException("fim da entrada ao ler '" + program.slots().get(slot).name() + "'"); }
                        locals[slot] = read(program.slots().get(slot).type(), line);
                    }
                    case WRITE -> { output.print(stack.pop()); output.flush(); }
                    case I2F -> stack.push(((Long)stack.pop()).doubleValue());
                    case NEG -> {
                        Object value = stack.pop();
                        if (value instanceof Long l) { stack.push(Math.negateExact(l)); }
                        else { stack.push(finite(-((Double)value))); }
                    }
                    case NOT -> stack.push(!((Boolean)stack.pop()));
                    case ADD, SUB, MUL, DIV, MOD -> {
                        Object right = stack.pop(), left = stack.pop(); stack.push(arithmetic(ins.op(), left, right));
                    }
                    case EQ, NE, LT, LE, GT, GE -> {
                        Object right = stack.pop(), left = stack.pop(); int cmp = compare(left, right);
                        stack.push(switch (ins.op()) { case EQ -> cmp == 0; case NE -> cmp != 0; case LT -> cmp < 0; case LE -> cmp <= 0; case GT -> cmp > 0; case GE -> cmp >= 0; default -> throw new IllegalStateException(); });
                    }
                    case JUMP -> pc = Integer.parseInt(ins.argument());
                    case JUMP_FALSE -> { if (!((Boolean)stack.pop())) { pc = Integer.parseInt(ins.argument()); } }
                    case HALT -> { if (!stack.isEmpty()) { throw new IllegalStateException("pilha não vazia no HALT"); } return; }
                }
            } catch (IOException e) { throw new VmException(ins, "não foi possível ler a entrada"); }
            catch (RuntimeException e) { throw new VmException(ins, e.getMessage() == null ? "pilha ou tipo inválido no objeto" : e.getMessage()); }
        }
        throw new IllegalArgumentException("Código objeto terminou sem HALT.");
    }
    private boolean matches(Type type, Object value) {
        return (type == Type.INT && value instanceof Long) || (type == Type.FLOAT && value instanceof Double) || (type == Type.CHAR && value instanceof Character);
    }
    private Object read(Type type, String text) {
        try {
            if (type == Type.INT) {
                if (!text.trim().matches("[+-]?[0-9]+")) { throw new NumberFormatException(); }
                return Long.parseLong(text.trim());
            }
            if (type == Type.FLOAT) { return finite(Double.parseDouble(text.trim())); }
            if (text.length() != 1 || text.charAt(0) > 127) { throw new NumberFormatException(); }
            return text.charAt(0);
        } catch (RuntimeException e) { throw new IllegalStateException("entrada inválida para " + type + ": '" + text + "'"); }
    }
    private static Double finite(double value) {
        if (!Double.isFinite(value)) { throw new ArithmeticException("resultado float fora da faixa finita"); }
        return value;
    }
    private Object arithmetic(ObjectCode.Op op, Object left, Object right) {
        if (left instanceof Long a && right instanceof Long b) {
            return switch (op) {
                case ADD -> Math.addExact(a, b); case SUB -> Math.subtractExact(a, b); case MUL -> Math.multiplyExact(a, b);
                case MOD -> { if (b == 0) { throw new ArithmeticException("resto por zero"); } yield a % b; }
                default -> throw new IllegalStateException("instrução aritmética com tipo inválido");
            };
        }
        double a = (Double)left, b = (Double)right;
        return finite(switch (op) {
            case ADD -> a + b; case SUB -> a - b; case MUL -> a * b;
            case DIV -> { if (b == 0.0) { throw new ArithmeticException("divisão por zero"); } yield a / b; }
            default -> throw new IllegalStateException("instrução aritmética com tipo inválido");
        });
    }
    private int compare(Object left, Object right) {
        if (left instanceof Long a && right instanceof Long b) { return Long.compare(a, b); }
        if (left instanceof Double a && right instanceof Double b) { return a.doubleValue() == b.doubleValue() ? 0 : Double.compare(a, b); }
        if (left instanceof Character a && right instanceof Character b) { return Character.compare(a, b); }
        if (left instanceof Boolean a && right instanceof Boolean b) { return Boolean.compare(a, b); }
        throw new IllegalStateException("comparação com tipos incompatíveis no objeto");
    }
}

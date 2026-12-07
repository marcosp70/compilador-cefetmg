package br.cefetmg.compilador.codegen;

import br.cefetmg.compilador.semantic.Type;
import java.util.ArrayList;
import java.util.List;

/** Formato textual de objeto LVM 1; endereços são índices de instrução a partir de zero. */
public record ObjectCode(List<Slot> slots, List<Instruction> instructions) {
    public enum Op { PUSH_INT, PUSH_FLOAT, PUSH_CHAR, PUSH_TEXT, PUSH_BOOL, LOAD, STORE, I2F,
        ADD, SUB, MUL, DIV, MOD, NEG, NOT, EQ, NE, LT, LE, GT, GE, JUMP, JUMP_FALSE, READ, WRITE, HALT }
    public record Slot(String name, Type type) { }
    public record Instruction(Op op, String argument, int line, int column) { }
    public ObjectCode { slots = List.copyOf(slots); instructions = List.copyOf(instructions); }

    public String serialize() {
        StringBuilder out = new StringBuilder("LVM 1\n");
        for (Slot slot : slots) { out.append("VAR\t").append(slot.name()).append('\t').append(slot.type().name()).append('\n'); }
        out.append("CODE\n");
        for (int i = 0; i < instructions.size(); i++) {
            Instruction ins = instructions.get(i);
            out.append(String.format(java.util.Locale.ROOT, "%04d\t%d\t%d\t%s", i, ins.line(), ins.column(), ins.op()));
            if (ins.argument() != null) { out.append('\t').append(quote(ins.argument())); }
            out.append('\n');
        }
        return out.toString();
    }

    public static ObjectCode parse(String text) {
        try {
            String[] lines = text.split("\\R");
            if (lines.length < 3 || !lines[0].equals("LVM 1")) { throw new IllegalArgumentException("cabeçalho LVM 1 ausente"); }
            List<Slot> slots = new ArrayList<>(); List<Instruction> instructions = new ArrayList<>();
            int n = 1;
            while (n < lines.length && lines[n].startsWith("VAR\t")) {
                String[] row = lines[n++].split("\t", -1);
                if (row.length != 3 || !row[1].matches("[A-Za-z_][A-Za-z0-9_]*") || slots.stream().anyMatch(s -> s.name().equals(row[1]))) { throw new IllegalArgumentException("variável inválida"); }
                Type type = Type.valueOf(row[2]);
                if (!type.numeric() && type != Type.CHAR) { throw new IllegalArgumentException("tipo de variável inválido"); }
                slots.add(new Slot(row[1], type));
            }
            if (n >= lines.length || !lines[n++].equals("CODE")) { throw new IllegalArgumentException("seção CODE ausente"); }
            while (n < lines.length) {
                String[] row = lines[n++].split("\t", -1);
                if (row.length < 4 || row.length > 5 || Integer.parseInt(row[0]) != instructions.size()) { throw new IllegalArgumentException("endereço ou instrução inválido"); }
                int line = Integer.parseInt(row[1]), column = Integer.parseInt(row[2]);
                if (line < 1 || column < 1) { throw new IllegalArgumentException("posição de fonte inválida"); }
                instructions.add(new Instruction(Op.valueOf(row[3]), row.length == 5 ? unquote(row[4]) : null, line, column));
            }
            if (instructions.isEmpty() || instructions.get(instructions.size() - 1).op() != Op.HALT) { throw new IllegalArgumentException("HALT final ausente"); }
            for (Instruction i : instructions) {
                boolean argument = switch (i.op()) {
                    case PUSH_INT, PUSH_FLOAT, PUSH_CHAR, PUSH_TEXT, PUSH_BOOL, LOAD, STORE, JUMP, JUMP_FALSE, READ -> true;
                    default -> false;
                };
                if (argument != (i.argument() != null)) { throw new IllegalArgumentException("operandos inválidos em " + i.op()); }
                switch (i.op()) {
                    case JUMP, JUMP_FALSE -> index(i.argument(), instructions.size());
                    case LOAD, STORE, READ -> index(i.argument(), slots.size());
                    case PUSH_INT -> Long.parseLong(i.argument());
                    case PUSH_FLOAT -> { if (!Double.isFinite(Double.parseDouble(i.argument()))) { throw new IllegalArgumentException("float não finito"); } }
                    case PUSH_CHAR -> { int c = Integer.parseInt(i.argument()); if (c < 0 || c > 127) { throw new IllegalArgumentException("char fora de ASCII"); } }
                    case PUSH_BOOL -> { if (!i.argument().equals("true") && !i.argument().equals("false")) { throw new IllegalArgumentException("lógico inválido"); } }
                    default -> { }
                }
            }
            return new ObjectCode(slots, instructions);
        } catch (RuntimeException e) { throw new IllegalArgumentException("Código objeto inválido: " + e.getMessage(), e); }
    }
    private static void index(String text, int size) {
        int n = Integer.parseInt(text);
        if (n < 0 || n >= size) { throw new IllegalArgumentException("endereço fora da faixa"); }
    }
    private static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '\\' || c == '"') { out.append('\\').append(c); }
            else if (c < 32 || c == 127) { out.append(String.format(java.util.Locale.ROOT, "\\u%04x", (int)c)); }
            else { out.append(c); }
        }
        return out.append('"').toString();
    }
    private static String unquote(String s) {
        if (s.length() < 2 || s.charAt(0) != '"' || s.charAt(s.length() - 1) != '"') { throw new IllegalArgumentException("operando sem aspas"); }
        StringBuilder out = new StringBuilder();
        for (int n = 1; n < s.length() - 1; n++) {
            char c = s.charAt(n);
            if (c == '\\') {
                if (++n >= s.length() - 1) { throw new IllegalArgumentException("escape incompleto"); }
                c = s.charAt(n);
                if (c == 'u') {
                    if (n + 4 >= s.length() - 1) { throw new IllegalArgumentException("escape Unicode incompleto"); }
                    c = (char)Integer.parseInt(s.substring(n + 1, n + 5), 16); n += 4;
                } else if (c != '\\' && c != '"') { throw new IllegalArgumentException("escape inválido"); }
            } else if (c == '"' || c < 32) { throw new IllegalArgumentException("operando inválido"); }
            out.append(c);
        }
        return out.toString();
    }
}

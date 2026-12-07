package br.cefetmg.compilador.vm;

import br.cefetmg.compilador.codegen.ObjectCode.Instruction;

public final class VmException extends RuntimeException {
    public VmException(Instruction instruction, String message) {
        super("Erro de execução na linha " + instruction.line() + ", coluna " + instruction.column() + ": " + message);
    }
}

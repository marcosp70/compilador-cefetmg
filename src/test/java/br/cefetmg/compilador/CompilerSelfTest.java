package br.cefetmg.compilador;

import br.cefetmg.compilador.codegen.ObjectCode;
import br.cefetmg.compilador.semantic.SemanticException;
import br.cefetmg.compilador.vm.VirtualMachine;
import br.cefetmg.compilador.vm.VmException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

/** Testes de contratos semânticos e execução do objeto serializado. */
public final class CompilerSelfTest {
    private static int executed;
    private static String source(String body) { return "program p begin " + body + " end."; }
    private static ObjectCode compile(String body) { return new Compiler().compile(source(body)); }
    private static void output(String body, String input, String expected) {
        ObjectCode object = compile(body);
        String encoded = object.serialize();
        ObjectCode loaded = ObjectCode.parse(encoded);
        check(loaded.serialize().equals(encoded), "objeto deve sobreviver à serialização");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new VirtualMachine().execute(loaded, new StringReader(input), new PrintStream(bytes, true, StandardCharsets.UTF_8), 100000);
        check(bytes.toString(StandardCharsets.UTF_8).equals(expected), "saída esperada '" + expected + "', obtida '" + bytes.toString(StandardCharsets.UTF_8) + "'");
        executed++;
    }
    private static void rejects(String body, String message) {
        try { compile(body); } catch (SemanticException e) {
            check(e.getMessage().contains(message), "diagnóstico semântico: " + e.getMessage()); executed++; return;
        }
        throw new AssertionError("Erro semântico não detectado: " + body);
    }
    private static void runtime(String body, String input, String message) {
        try { new VirtualMachine().execute(ObjectCode.parse(compile(body).serialize()), new StringReader(input), System.out, 1000); }
        catch (VmException e) { check(e.getMessage().contains(message), e.getMessage()); executed++; return; }
        throw new AssertionError("Erro de execução não detectado: " + body);
    }
    private static void invalidObject(String text) {
        try { ObjectCode.parse(text); } catch (IllegalArgumentException e) { executed++; return; }
        throw new AssertionError("Objeto inválido aceito");
    }
    private static void check(boolean valid, String reason) { if (!valid) { throw new AssertionError(reason); } }
    public static void main(String[] args) {
        rejects("a=1", "não declarada");
        rejects("a=int; a=1; write(A)", "não declarada");
        rejects("a,a=int; a=1", "já declarada");
        rejects("a=int; a=float; a=1", "já declarada");
        rejects("a=int; read(b)", "não declarada");
        rejects("a=int; a=b+1", "não declarada");
        rejects("a=int; a=1.5", "incompatível");
        rejects("a=int; a=4/2", "incompatível");
        rejects("a=char; a=65", "incompatível");
        rejects("a=int; a='A'", "incompatível");
        rejects("a=char; a='a'; write(a+1)", "numéricos");
        rejects("a=float; a=2.5; write(a%2)", "dois operandos int");
        rejects("write(1&&2)", "lógicos");
        rejects("write(!1)", "lógico");
        rejects("write(-'a')", "numérico");
        rejects("if 1 then write(1) end", "condição");
        rejects("a=int; a=(1<2)", "incompatível");
        rejects("if ('a'<1) then write(1) end", "incompatíveis");
        rejects("if (1=='1') then write(1) end", "incompatíveis");
        rejects("if 1==2 then write(x) end", "não declarada");
        rejects("write(9223372036854775808)", "fora da faixa");
        rejects("write(" + "9".repeat(400) + ".0)", "fora da faixa");
        output("a=int; a=2+3*4; write(a)", "", "14");
        output("a=float; a=5/2; write(a)", "", "2.5");
        output("a=float; a=2; write(a+0.5)", "", "2.5");
        output("write(5.5-2); write(2*1.5)", "", "3.53.0");
        output("write(-5%2)", "", "-1");
        output("write(-2.5)", "", "-2.5");
        output("a, A=int; a=3; A=4; write(a); write(A)", "", "34");
        output("c=char; c='x'; write(c)", "", "x");
        output("if ('a'<'b') then write(1) else write(0) end", "", "1");
        output("if (1>=1) && (2<=2) then write(1) end", "", "1");
        output("if (1!=2) && !(1==2) then write(1) end", "", "1");
        output("if 1>2 then write(0) else write(1) end", "", "1");
        output("if 1>2 then write(0) end; write(1)", "", "1");
        output("x=int; x=0; while x<3 do x=x+1; write(x) end", "", "123");
        output("x=int; x=0; repeat x=x+1 until x>=3; write(x)", "", "3");
        output("x=int; x=0; repeat x=x+1 until x>0; write(x)", "", "1");
        output("x=int; x=0; while x>0 do write(x) end; write(9)", "", "9");
        output("i,j=int; i=0; repeat j=0; while j<2 do write(i); j=j+1 end; i=i+1 until i==2", "", "0011");
        output("if (1==2) && ((1/0)>0) then write(0) else write(1) end", "", "1");
        output("if (1==1) || ((1/0)>0) then write(1) else write(0) end", "", "1");
        output("if (1==2) || (2==2) then write(1) end", "", "1");
        output("write(((1==1)==(2==2)))", "", "true");
        output("write(((-0.0)==0.0))", "", "true");
        output("write((9007199254740992<9007199254740993))", "", "true");
        output("a=int; b=float; c=char; read(a); read(b); read(c); write(a); write(b); write(c)", "7\n2.5\nN\n", "72.5N");
        output("c=char; read(c); write(c)", " \n", " ");
        output("write(\"\"); write(\"a\\b\")", "", "a\\b");
        runtime("write(1/0)", "", "divisão por zero");
        runtime("write(1%0)", "", "resto por zero");
        runtime("write(9223372036854775807+1)", "", "overflow");
        runtime("a=int; write(a)", "", "sem valor inicializado");
        runtime("a=int; read(a)", "1.2\n", "entrada inválida");
        runtime("a=float; read(a)", "NaN\n", "entrada inválida");
        runtime("a=char; read(a)", "ab\n", "entrada inválida");
        runtime("a=int; read(a)", "", "fim da entrada");
        runtime("while 1==1 do write(\"\") end", "", "limite");
        invalidObject("inválido");
        invalidObject("LVM 1\nCODE\n0000\t1\t1\tJUMP\t\"99\"\n0001\t1\t1\tHALT\n");
        invalidObject("LVM 1\nCODE\n0000\t1\t1\tLOAD\t\"0\"\n0001\t1\t1\tHALT\n");
        try { new Compiler().compile("program p\nbegin\nwrite(x)\nend."); }
        catch (SemanticException e) { check(e.getLine()==3 && e.getColumn()==7, "posição semântica"); executed++; }
        System.out.println("OK - " + executed + " testes semânticos, de objeto e de execução passaram.");
    }
}

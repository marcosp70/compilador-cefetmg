package br.cefetmg.compilador;

import br.cefetmg.compilador.lexer.LexicalException;
import br.cefetmg.compilador.parser.SyntaxException;
import br.cefetmg.compilador.semantic.SemanticException;
import br.cefetmg.compilador.codegen.ObjectCode;
import br.cefetmg.compilador.vm.VirtualMachine;
import br.cefetmg.compilador.vm.VmException;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
            usage();
            return;
        }
        try {
            if (args.length == 2 && args[0].equals("--execute")) {
                ObjectCode object = ObjectCode.parse(Files.readString(Paths.get(args[1]), StandardCharsets.UTF_8));
                new VirtualMachine().execute(object, new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out);
                return;
            }
            if (args.length < 1 || args[0].startsWith("-")) { throw new IllegalArgumentException("Informe um arquivo fonte."); }
            boolean run = false, check = false;
            Path sourcePath = Paths.get(args[0]), outputPath = null;
            for (int i = 1; i < args.length; i++) {
                switch (args[i]) {
                    case "--run" -> { if (run) { throw new IllegalArgumentException("Opção --run repetida."); } run = true; }
                    case "--check" -> { if (check) { throw new IllegalArgumentException("Opção --check repetida."); } check = true; }
                    case "-o" -> {
                        if (outputPath != null || ++i >= args.length) { throw new IllegalArgumentException("Use -o <arquivo-objeto> uma vez."); }
                        outputPath = Paths.get(args[i]);
                    }
                    default -> throw new IllegalArgumentException("Opção desconhecida: " + args[i]);
                }
            }
            if (check && (run || outputPath != null)) { throw new IllegalArgumentException("--check não pode ser combinado com --run ou -o."); }
            if (outputPath == null) {
                String name = sourcePath.getFileName().toString(); int dot = name.lastIndexOf('.');
                outputPath = sourcePath.resolveSibling((dot > 0 ? name.substring(0, dot) : name) + ".lvm");
            }
            if (!check && (outputPath.toAbsolutePath().normalize().equals(sourcePath.toAbsolutePath().normalize())
                    || (Files.exists(outputPath) && Files.isSameFile(sourcePath, outputPath)))) {
                throw new IllegalArgumentException("O objeto deve ter caminho diferente do fonte.");
            }
            ObjectCode object = new Compiler().compile(Files.readString(sourcePath, StandardCharsets.UTF_8));
            if (!check) { Files.writeString(outputPath, object.serialize(), StandardCharsets.UTF_8); }
            System.out.println("Resultado: SUCESSO - análise léxica, sintática e semântica concluída sem erros.");
            if (!check) { System.out.println("Código objeto: " + outputPath); }
            if (run) {
                new VirtualMachine().execute(object, new InputStreamReader(System.in, StandardCharsets.UTF_8), System.out);
            }
        } catch (LexicalException e) {
            System.out.println(e.format());
            System.out.println("Resultado: FALHA - erro léxico.");
            System.exit(1);
        } catch (SyntaxException e) {
            System.out.println(e.format());
            System.out.println("Resultado: FALHA - erro sintático.");
            System.exit(1);
        } catch (SemanticException e) {
            System.out.println(e.format());
            System.out.println("Resultado: FALHA - erro semântico.");
            System.exit(1);
        } catch (VmException e) {
            System.err.println(e.getMessage());
            System.exit(3);
        } catch (IOException e) {
            System.err.println("Erro de arquivo: " + e.getMessage());
            System.exit(2);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            usage();
            System.exit(2);
        }
    }

    private static void usage() {
        System.out.println("Uso: java -jar dist/compilador-etapa3.jar <fonte> [-o <objeto.lvm>] [--run]");
        System.out.println("     java -jar dist/compilador-etapa3.jar <fonte> --check");
        System.out.println("     java -jar dist/compilador-etapa3.jar --execute <objeto.lvm>");
        System.out.println("Etapa 3: encerra no primeiro erro; não exibe tokens ou tabela de símbolos.");
    }
}

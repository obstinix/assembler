import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pass 2: combines intermediate code with the symbol table to produce machine code. */
public class Pass2 {
    final List<String> machineCode = new ArrayList<>();
    final List<String> errors = new ArrayList<>();

    void generate(List<String> symbolLines, List<String> intermediate) {
        Map<String, Integer> symbolTable = new HashMap<>();
        for (String line : symbolLines) {
            String[] parts = line.trim().split("\\s+");
            symbolTable.put(parts[0], Integer.parseInt(parts[1]));
        }

        int locationCounter = 0;
        for (String line : intermediate) {
            String[] parts = line.substring(1, line.length() - 1).split(", ");
            Opcode op = Opcode.valueOf(parts[1]);
            switch (op) {
                case START:
                    locationCounter = Integer.parseInt(parts[2]);
                    break;
                case END:
                    break;
                case DC:
                    machineCode.add(String.format("%-8d %s", locationCounter++, parts[2]));
                    break;
                case DS:
                    locationCounter += Integer.parseInt(parts[2]);
                    break;
                default:
                    Integer address = symbolTable.get(parts[3]);
                    if (address == null) {
                        errors.add("undefined symbol '" + parts[3] + "' in " + op + " at address " + locationCounter);
                    } else {
                        machineCode.add(String.format("%-8d %02d %s %03d", locationCounter, op.code, parts[2], address));
                    }
                    locationCounter++;
            }
        }
    }

    public static void main(String[] args) {
        Pass2 pass = new Pass2();
        try {
            pass.generate(Files.readAllLines(Path.of("symtab.txt")), Files.readAllLines(Path.of("intermediate.txt")));
        } catch (IOException e) {
            System.err.println("Cannot read Pass 1 output (run Pass 1 first): " + e);
            System.exit(1);
        } catch (RuntimeException e) {
            System.err.println("Pass 1 output is damaged (run Pass 1 again): " + e);
            System.exit(1);
        }
        if (!pass.errors.isEmpty()) {
            pass.errors.forEach(System.err::println);
            System.err.println("Pass 2 failed: " + pass.errors.size() + " error(s)");
            System.exit(1);
        }
        System.out.println("Address  Code");
        pass.machineCode.forEach(System.out::println);
    }
}

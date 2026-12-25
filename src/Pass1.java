import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pass 1: assigns an address to every statement, builds the symbol table and writes intermediate code. */
public class Pass1 {
    private static final List<String> REGISTERS = Arrays.asList("AREG", "BREG", "CREG", "DREG");

    final Map<String, Integer> symbolTable = new LinkedHashMap<>();
    final List<String> intermediate = new ArrayList<>();
    final List<String> errors = new ArrayList<>();

    private int locationCounter = 0;
    private int lineNumber = 0;
    private boolean ended = false;

    void assemble(List<String> source) {
        for (String line : source) {
            lineNumber++;
            line = line.trim();
            if (line.isEmpty()) continue;
            if (ended) {
                error("statement after END");
                return;
            }
            processStatement(line.split("[\\s,]+"));
        }
        if (!ended) errors.add("missing END");
    }

    private void processStatement(String[] parts) {
        String label = null;
        int position = 0;
        Opcode op = Opcode.find(parts[0]);
        if (op == null && parts.length > 1) {
            op = Opcode.find(parts[1]);
            label = parts[0];
            position = 1;
        }
        if (op == null) {
            error("unknown mnemonic '" + parts[0] + "'");
            return;
        }

        if (label != null) {
            if (op.type.equals("AD")) {
                error(op + " cannot have a label");
                return;
            }
            defineSymbol(label);
        }

        String[] operands = Arrays.copyOfRange(parts, position + 1, parts.length);
        switch (op) {
            case START: start(operands); break;
            case END: end(operands); break;
            case DC: declareConstant(operands); break;
            case DS: declareStorage(operands); break;
            default: instruction(op, operands);
        }
    }

    private void start(String[] operands) {
        if (!intermediate.isEmpty() || !symbolTable.isEmpty()) {
            error("START must be the first statement");
            return;
        }
        Integer address = singleNumber(Opcode.START, operands, 0);
        if (address == null) return;
        locationCounter = address;
        intermediate.add("[AD, START, " + address + "]");
    }

    private void end(String[] operands) {
        ended = true;
        if (operands.length > 0) error("END takes no operand");
        intermediate.add("[AD, END]");
    }

    private void declareConstant(String[] operands) {
        if (operands.length == 1) operands[0] = operands[0].replaceAll("^'(.*)'$", "$1");
        Integer value = singleNumber(Opcode.DC, operands, Integer.MIN_VALUE);
        if (value != null) intermediate.add("[DL, DC, " + value + "]");
        locationCounter++;
    }

    private void declareStorage(String[] operands) {
        Integer words = singleNumber(Opcode.DS, operands, 1);
        if (words == null) return;
        intermediate.add("[DL, DS, " + words + "]");
        try {
            locationCounter = Math.addExact(locationCounter, words);
        } catch (ArithmeticException e) {
            error("DS " + words + " runs past the largest address");
        }
    }

    private void instruction(Opcode op, String[] operands) {
        if (operands.length != 2) {
            error(op + " needs a register and a symbol");
        } else if (!REGISTERS.contains(operands[0])) {
            error("unknown register '" + operands[0] + "'");
        } else if (!isSymbol(operands[1])) {
            error("invalid symbol '" + operands[1] + "'");
        } else {
            int register = REGISTERS.indexOf(operands[0]) + 1;
            intermediate.add("[IS, " + op + ", " + register + ", " + operands[1] + "]");
        }
        locationCounter++;
    }

    private void defineSymbol(String name) {
        if (!isSymbol(name)) {
            error("invalid symbol '" + name + "'");
        } else if (symbolTable.putIfAbsent(name, locationCounter) != null) {
            error("symbol '" + name + "' is already defined");
        }
    }

    private static boolean isSymbol(String text) {
        return text.matches("[A-Za-z][A-Za-z0-9_]*")
                && Opcode.find(text) == null
                && !REGISTERS.contains(text);
    }

    private Integer singleNumber(Opcode op, String[] operands, int minimum) {
        if (operands.length != 1) {
            error(op + " needs exactly one number");
            return null;
        }
        try {
            int value = Integer.parseInt(operands[0]);
            if (value >= minimum) return value;
            error(op + " needs a number of at least " + minimum + ", got " + value);
        } catch (NumberFormatException e) {
            error(op + " needs a whole number, got '" + operands[0] + "'");
        }
        return null;
    }

    private void error(String message) {
        errors.add("line " + lineNumber + ": " + message);
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            System.err.println("Usage: java Pass1 [source.asm]");
            System.exit(2);
        }
        Path source = Path.of(args.length == 1 ? args[0] : "input.asm");
        Path symbols = Path.of("symtab.txt");
        Path intermediate = Path.of("intermediate.txt");
        // A failed run must not leave earlier output for Pass 2 to pick up.
        Files.deleteIfExists(symbols);
        Files.deleteIfExists(intermediate);

        Pass1 pass = new Pass1();
        try {
            pass.assemble(Files.readAllLines(source));
        } catch (IOException e) {
            System.err.println("Cannot read " + source + ": " + e);
            System.exit(1);
        }
        if (!pass.errors.isEmpty()) {
            for (String error : pass.errors) System.err.println(source + ": " + error);
            System.err.println("Pass 1 failed: " + pass.errors.size() + " error(s)");
            System.exit(1);
        }

        List<String> symbolLines = new ArrayList<>();
        pass.symbolTable.forEach((name, address) -> symbolLines.add(name + " " + address));
        Files.write(symbols, symbolLines);
        Files.write(intermediate, pass.intermediate);
        System.out.println("Pass 1 completed: wrote symtab.txt and intermediate.txt");
    }
}

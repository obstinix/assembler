import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Dependency-free tests. Run with: java -cp out AssemblerTest */
public class AssemblerTest {
    private static int run = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        String data = "\nNUM DC 5\nONE DC 1\nRESULT DS 1\nEND";

        code("sample program", "START 100\nMOVER AREG, NUM\nADD BREG, ONE\nMOVEM AREG, RESULT" + data,
                "100 04 1 103", "101 01 2 104", "102 05 1 105", "103 5", "104 1");
        for (String[] op : new String[][] {{"ADD", "01"}, {"MOVER", "04"}, {"MOVEM", "05"}}) {
            String[] registers = {"AREG", "BREG", "CREG", "DREG"};
            for (int i = 0; i < registers.length; i++) {
                code(op[0] + " " + registers[i], "START 10\n" + op[0] + " " + registers[i] + ", X\nX DS 1\nEND",
                        "10 " + op[1] + " " + (i + 1) + " 011");
            }
        }
        code("label on an instruction", "START 100\nLOOP MOVER AREG, LOOP\nEND", "100 04 1 100");
        code("DS reserves every word", "START 100\nMOVER AREG, Y\nX DS 3\nY DC 9\nEND", "100 04 1 104", "104 9");
        code("signed and quoted constants", "START 0\nA DC -5\nB DC '7'\nC DC '-8'\nEND", "0 -5", "1 7", "2 -8");
        code("no START begins at 0", "X DC 1\nEND", "0 1");
        code("unlabelled data", "START 5\nDC 1\nDS 2\nDC 3\nEND", "5 1", "8 3");
        code("blank lines and spacing", "START 1\n\n   MOVER   AREG,X  \n\t\nX DC 2\nEND\n\n", "1 04 1 002", "2 2");
        code("symbol names containing statement names", "START 1\nMOVER AREG, DISDC\nDISDC DC 2\nEND", "1 04 1 002", "2 2");
        code("empty program", "START 100\nEND");

        rejected("unknown mnemonic", "START 1\nFOO AREG, X\nX DC 1\nEND", "line 2: unknown mnemonic 'FOO'");
        rejected("unknown register", "START 1\nMOVER ZREG, X\nX DC 1\nEND", "line 2: unknown register 'ZREG'");
        rejected("missing operand", "START 1\nMOVER AREG\nEND", "line 2: MOVER needs a register and a symbol");
        rejected("extra operand", "START 1\nX DC 1 2\nEND", "line 2: DC needs exactly one number");
        rejected("number as operand", "START 1\nADD AREG, 5\nEND", "line 2: invalid symbol '5'");
        rejected("duplicate symbol", "START 1\nX DC 1\nX DC 2\nEND", "line 3: symbol 'X' is already defined");
        rejected("register as label", "START 1\nAREG DC 1\nEND", "line 2: invalid symbol 'AREG'");
        rejected("text constant", "START 1\nX DC five\nEND", "line 2: DC needs a whole number, got 'five'");
        rejected("constant out of range", "X DC 99999999999\nEND", "line 1: DC needs a whole number, got '99999999999'");
        rejected("zero-word DS", "X DS 0\nEND", "line 1: DS needs a number of at least 1, got 0");
        rejected("DS past the last address", "START 2147483647\nX DS 1\nEND",
                "line 2: DS 1 runs past the largest address");
        rejected("negative START", "START -1\nEND", "line 1: START needs a number of at least 0, got -1");
        rejected("START without address", "START\nEND", "line 1: START needs exactly one number");
        rejected("late START", "X DC 1\nSTART 5\nEND", "line 2: START must be the first statement");
        rejected("data after END", "START 1\nEND\nX DC 1", "line 3: statement after END");
        rejected("missing END", "START 1\nX DC 1", "missing END");
        rejected("empty file", "", "missing END");
        rejected("every error is reported", "FOO\nX DC a\nEND",
                "line 1: unknown mnemonic 'FOO'", "line 2: DC needs a whole number, got 'a'");
        rejected("undefined symbol", "START 7\nMOVER AREG, NOPE\nEND", "undefined symbol 'NOPE' in MOVER at address 7");

        System.out.println(run - failed + " of " + run + " tests passed");
        if (failed > 0) System.exit(1);
    }

    private static void code(String name, String source, String... expected) {
        check(name, source, false, expected);
    }

    private static void rejected(String name, String source, String... expected) {
        check(name, source, true, expected);
    }

    private static void check(String name, String source, boolean expectErrors, String... expected) {
        run++;
        Pass1 first = new Pass1();
        first.assemble(Arrays.asList(source.split("\n")));
        List<String> errors = first.errors;
        List<String> actual = new ArrayList<>();
        if (errors.isEmpty()) {
            List<String> symbols = new ArrayList<>();
            first.symbolTable.forEach((symbol, address) -> symbols.add(symbol + " " + address));
            Pass2 second = new Pass2();
            second.generate(symbols, first.intermediate);
            errors = second.errors;
            for (String line : second.machineCode) actual.add(line.replaceFirst(" +", " "));
        }
        if (expectErrors || !errors.isEmpty()) actual = errors;
        if (expectErrors == errors.isEmpty() || !actual.equals(Arrays.asList(expected))) {
            failed++;
            System.out.println("FAILED " + name + "\n  expected " + Arrays.asList(expected) + "\n  got      " + actual);
        }
    }
}

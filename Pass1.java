import java.io.*;
import java.util.*;

public class Pass1 {
    public static void main(String[] args) throws Exception {
        Map<String, String> opcodeTable = new HashMap<>();
        opcodeTable.put("START", "AD");
        opcodeTable.put("END", "AD");
        opcodeTable.put("MOVER", "IS");
        opcodeTable.put("MOVEM", "IS");
        opcodeTable.put("ADD", "IS");
        opcodeTable.put("DC", "DL");
        opcodeTable.put("DS", "DL");

        Map<String, Integer> registers = new HashMap<>();
        registers.put("AREG", 1);
        registers.put("BREG", 2);
        registers.put("CREG", 3);
        registers.put("DREG", 4);

        Map<String, Integer> symbolTable = new LinkedHashMap<>();
        List<String> intermediate = new ArrayList<>();

        BufferedReader br = new BufferedReader(new FileReader("input.asm"));
        String line;
        int locationCounter = 0;

        while ((line = br.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("[\\s,]+");

            if (parts[0].equals("START")) {
                locationCounter = Integer.parseInt(parts[1]);
                intermediate.add("[AD, START, " + locationCounter + "]");
                continue;
            }

            if (parts[0].equals("END")) {
                intermediate.add("[AD, END]");
                break;
            }

            if (parts.length >= 2 && parts[1].equals("DC")) {
                symbolTable.put(parts[0], locationCounter);
                intermediate.add("[DL, DC, " + parts[2] + "]");
                locationCounter++;
            } else if (parts.length >= 2 && parts[1].equals("DS")) {
                symbolTable.put(parts[0], locationCounter);
                intermediate.add("[DL, DS, " + parts[2] + "]");
                locationCounter += Integer.parseInt(parts[2]);
            } else {
                String mnemonic = parts[0];
                if (!opcodeTable.containsKey(mnemonic))
                    mnemonic = parts[1];
                String opcodeType = opcodeTable.get(mnemonic);
                int reg = registers.getOrDefault(parts[1].replace(",", ""), 0);
                String sym = parts[2];
                intermediate.add("[IS, " + mnemonic + ", " + reg + ", " + sym + "]");
                locationCounter++;
            }
        }
        br.close();

        // Write symbol table
        try (PrintWriter pw = new PrintWriter("symtab.txt")) {
            for (Map.Entry<String, Integer> e : symbolTable.entrySet()) {
                pw.println(e.getKey() + " " + e.getValue());
            }
        }

        // Write intermediate code
        try (PrintWriter pw = new PrintWriter("intermediate.txt")) {
            for (String s : intermediate) {
                pw.println(s);
            }
        }

        System.out.println("Pass 1 completed ✅");
        System.out.println("Generated symtab.txt and intermediate.txt");
    }
}

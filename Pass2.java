import java.io.*;
import java.util.*;

public class Pass2 {
    static class Symbol {
        String name;
        int address;

        Symbol(String name, int address) {
            this.name = name;
            this.address = address;
        }
    }

    // Load Symbol Table
    public static Map<String, Integer> loadSymbolTable(String filename) {
        Map<String, Integer> symtab = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length == 2)
                    symtab.put(parts[0], Integer.parseInt(parts[1]));
            }
        } catch (Exception e) {
            System.out.println("Error reading symbol table: " + e.getMessage());
        }
        return symtab;
    }

    public static void main(String[] args) {
        Map<String, Integer> symtab = loadSymbolTable("symtab.txt");

        try (BufferedReader br = new BufferedReader(new FileReader("intermediate.txt"))) {
            String line;
            System.out.println("Pass 2 Output (Machine Code):");

            while ((line = br.readLine()) != null) {
                line = line.trim();

                if (line.contains("IS")) {
                    // Example: ['IS', 'MOVER', 1, 'NUM']
                    String[] parts = line.replace("[", "").replace("]", "")
                                         .replace("'", "").replace(",", "")
                                         .trim().split("\\s+");

                    // parts[0]=IS, parts[1]=MOVER, parts[2]=1, parts[3]=NUM
                    String mnemonic = parts[1];
                    int reg = Integer.parseInt(parts[2]);
                    String sym = parts[3];
                    int addr = symtab.getOrDefault(sym, 0);
                    System.out.println(mnemonic + " " + reg + " " + addr);
                }

                else if (line.contains("DL") && line.contains("DC")) {
                    // Example: ['DL', 'DC', '5']
                    String val = line.replaceAll("[^0-9]", ""); // extract number
                    System.out.println(val);
                }
            }
        } catch (Exception e) {
            System.out.println("Error reading intermediate file: " + e.getMessage());
        }
    }
}

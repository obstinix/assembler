/** The supported statements, with their class and (for instructions) numeric operation code. */
enum Opcode {
    START("AD", -1),
    END("AD", -1),
    DC("DL", -1),
    DS("DL", -1),
    ADD("IS", 1),
    MOVER("IS", 4),
    MOVEM("IS", 5);

    final String type;
    final int code;

    Opcode(String type, int code) {
        this.type = type;
        this.code = code;
    }

    static Opcode find(String mnemonic) {
        for (Opcode op : values()) {
            if (op.name().equals(mnemonic)) return op;
        }
        return null;
    }
}

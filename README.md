# Assembler

A two-pass assembler in Java for the small hypothetical machine used in systems-programming textbooks. It turns symbolic assembly into addressed numeric machine code and reports source errors by line number.

![Terminal session: compiling, testing and running both passes](assets/demo.gif)

## How it works

An instruction can refer to a symbol that is declared further down, so one read of the source is not enough. Pass 1 works out the address of every symbol. Pass 2 uses those addresses to produce the code.

```mermaid
flowchart LR
    A[source.asm] --> P1[Pass 1<br/>validate, assign addresses]
    P1 --> S[symtab.txt]
    P1 --> I[intermediate.txt]
    S --> P2[Pass 2<br/>resolve symbols, encode]
    I --> P2
    P2 --> M[machine code on stdout]
    P1 -. errors with line numbers .-> E[stderr, exit code 1]
    P2 -. undefined symbols .-> E
```

| File | Role |
|---|---|
| [`src/Opcode.java`](src/Opcode.java) | Table of supported statements and numeric codes |
| [`src/Pass1.java`](src/Pass1.java) | Parsing, validation, location counter, symbol table, intermediate code |
| [`src/Pass2.java`](src/Pass2.java) | Symbol resolution and code generation |
| [`test/AssemblerTest.java`](test/AssemblerTest.java) | Tests that run source through both passes |

## Usage

Needs JDK 11 or later and nothing else.

```bash
javac -d out src/*.java test/*.java
java -cp out Pass1 examples/sample.asm
java -cp out Pass2
```

Pass 1 reads `input.asm` if no file is given. It writes `symtab.txt` and `intermediate.txt` to the current directory, and Pass 2 reads them from there.

## Example

[`examples/sample.asm`](examples/sample.asm):

```asm
START 100
MOVER AREG, NUM
ADD BREG, ONE
MOVEM AREG, RESULT
NUM DC 5
ONE DC 1
RESULT DS 1
END
```

`symtab.txt` after Pass 1:

```text
NUM 103
ONE 104
RESULT 105
```

`intermediate.txt` after Pass 1:

```text
[AD, START, 100]
[IS, MOVER, 1, NUM]
[IS, ADD, 2, ONE]
[IS, MOVEM, 1, RESULT]
[DL, DC, 5]
[DL, DC, 1]
[DL, DS, 1]
[AD, END]
```

Output of Pass 2:

```text
Address  Code
100      04 1 103
101      01 2 104
102      05 1 105
103      5
104      1
```

An instruction word is `opcode register address`, in decimal. So `04 1 103` means "move the word at 103 into AREG". `DS` reserves words without giving them a value, so address 105 has no line.

Errors are collected and reported together. For [`examples/errors.asm`](examples/errors.asm):

```text
examples/errors.asm: line 2: unknown mnemonic 'MOVE'
examples/errors.asm: line 3: unknown register 'EREG'
examples/errors.asm: line 4: MOVER needs a register and a symbol
examples/errors.asm: line 5: DC needs a whole number, got 'five'
examples/errors.asm: line 6: symbol 'NUM' is already defined
Pass 1 failed: 5 error(s)
```

## Supported statements

| Statement | Class | Code | Meaning |
|---|---|---|---|
| `START n` | AD, directive | | Begin at address `n`. Optional; the default is 0 |
| `END` | AD, directive | | End of source. Required, and must come last |
| `[label] ADD reg, symbol` | IS, instruction | 01 | Add the word at `symbol` to `reg` |
| `[label] MOVER reg, symbol` | IS, instruction | 04 | Move memory to register |
| `[label] MOVEM reg, symbol` | IS, instruction | 05 | Move register to memory |
| `[label] DC n` | DL, declaration | | Store the integer constant `n`, which may be signed or quoted |
| `[label] DS n` | DL, declaration | | Reserve `n` words |

Registers `AREG`, `BREG`, `CREG` and `DREG` are encoded as 1 to 4. Names are case-sensitive. Each instruction and constant takes one word.

## Tests

```bash
java -cp out AssemblerTest
```

The tests cover every instruction with every register, forward and backward references, storage layout, constants, and each error message.

## Limitations

- The machine is hypothetical, so the output is for reading and does not run on a real processor.
- There are no literals, expressions, comments, macros, branch instructions, or the `ORIGIN`, `EQU` and `LTORG` directives.

package filesystemsimulator.ui;

import java.util.ArrayList;
import java.util.List;

import org.jline.terminal.Attributes;

import filesystemsimulator.ui.Console.KeyEnum;
import filesystemsimulator.ui.Console.TextColor;

public class TextEditor {
    private Console console;
    private List<StringBuilder> lines;
    private int row;
    private int col;
    private int firstVisibleRow;

    private boolean modified;
    private boolean readOnly;
    private String fileName;

    public TextEditor(Console console) {
        this.console = console;
        this.lines = new ArrayList<>();
        this.lines.add(new StringBuilder());
        this.row = 0;
        this.col = 0;
        this.firstVisibleRow = 0;
        this.modified = false;
        this.readOnly = false;
        this.fileName = null;
    }

    // abre el editor, devuelve el texto nuevo si el usuario guardo, o null si no
    public String edit(String text, String fileName, boolean readOnly) {
        this.fileName = fileName;
        this.readOnly = readOnly;
        loadLines(text);
        row = 0;
        col = 0;
        firstVisibleRow = 0;
        modified = false;

        Attributes original = console.enterRawMode();
        try {
            while (true) {
                if (!console.hasPendingInput()) { // para evitar error visual al pegar mucho texto
                    adjustScroll();
                    draw();
                }
                KeyEnum key = console.readKey();

                if (key == KeyEnum.CTRL_X) {
                    if (!modified) {
                        return null; // no hubo cambios, no hay nada que guardar
                    }
                    if (askSave()) {
                        return getText();
                    }
                    return null;
                }

                if (key == KeyEnum.UP || key == KeyEnum.DOWN || key == KeyEnum.LEFT || key == KeyEnum.RIGHT) {
                    moveArrow(key);
                    continue;
                }

                if (readOnly) {
                    continue; // en solo lectura no se puede escribir ni borrar
                }

                // operaciones de edición
                if (key == KeyEnum.CHAR) {
                    insertChar(console.getLastChar());
                } else if (key == KeyEnum.ENTER) {
                    newLine();
                } else if (key == KeyEnum.BACKSPACE) {
                    deleteChar();
                }
            }
        } finally {
            console.terminal.setAttributes(original); // dejar la consola como estaba
            console.clearScreen();
        }
    }

    // "Hola\nMundo" se convierte en [Hola, Mundo]
    private void loadLines(String text) {
        lines.clear();
        String[] parts = text.replace("\r", "").split("\n", -1); // -1 es para no perder lineas vacias al final
        for (String part : parts) {
            lines.add(new StringBuilder(part));
        }
        if (lines.isEmpty()) {
            lines.add(new StringBuilder());
        }
    }

    // cuantas lineas del texto caben
    private int getVisibleRows() {
        return Math.max(1, console.getHeight() - 2);
    }

    private void adjustScroll() {
        int visible = getVisibleRows();
        if (row < firstVisibleRow) {
            firstVisibleRow = row; // se salió por arriba
        }
        if (row >= firstVisibleRow + visible) {
            firstVisibleRow = row - visible + 1; // se salió por abajo
        }
    }

    private void draw() {
        int width = console.getWidth();
        int height = console.getHeight();
        console.clearScreen();

        // barra de arriba
        String title = " note - " + fileName;
        if (modified) {
            title += " [modificado]";
        }
        if (readOnly) {
            title += " [solo lectura]";
        }
        console.moveCursor(1, 1);
        console.print(console.getColoredText(title, TextColor.CYAN));

        int visible = getVisibleRows();
        for (int i = 0; i < visible; i++) {
            int lineIndex = firstVisibleRow + i;
            if (lineIndex >= lines.size()) {
                break;
            }
            String line = lines.get(lineIndex).toString();
            if (line.length() > width) {
                line = line.substring(0, width);    // solo lo que cabe a lo ancho
            }
            console.moveCursor(i + 2, 1);
            console.print(line);
        }

        console.moveCursor(height, 1);
        console.print(console.getColoredText(" [Ctrl+X] salir     Ln " + (row + 1) + ", Col " + (col + 1), TextColor.CYAN));

        // poner el cursor donde va en el texto
        int screenCol = Math.min(col + 1, width);
        console.moveCursor(row - firstVisibleRow + 2, screenCol);
    }

    private void moveArrow(KeyEnum key) {
        if (key == KeyEnum.UP && row > 0) {
            row--;
        } else if (key == KeyEnum.DOWN && row < lines.size() - 1) {
            row++;
        } else if (key == KeyEnum.LEFT) {
            if (col > 0) {
                col--;
            } else if (row > 0) { // para subir al final de la anterior
                row--;
                col = lines.get(row).length();
            }
        } else if (key == KeyEnum.RIGHT) {
            if (col < lines.get(row).length()) {
                col++;
            } else if (row < lines.size() - 1) { // para bajar al inicio de la siguiente
                row++;
                col = 0;
            }
        }

        if (col > lines.get(row).length()) {
            col = lines.get(row).length();
        }
    }

    private void insertChar(char c) {
        if (c == '\t') {
            for (int i = 0; i < 4; i++) {
                lines.get(row).insert(col, ' ');
                col++;
            }
            modified = true;
            return;
        }
        lines.get(row).insert(col, c);
        col++;
        modified = true;
    }

    // ENTER: "Hola|Mundo" -> "Hola" y "Mundo"
    private void newLine() {
        StringBuilder line = lines.get(row);
        String rest = line.substring(col);  // lo que esta a la derecha del cursor
        line.setLength(col);
        lines.add(row + 1, new StringBuilder(rest));
        row++;
        col = 0;
        modified = true;
    }

    // borra la letra anterior, o une con la linea de arriba
    private void deleteChar() {
        if (col > 0) {
            lines.get(row).deleteCharAt(col - 1);
            col--;
            modified = true;
        } else if (row > 0) {
            StringBuilder previous = lines.get(row - 1);
            col = previous.length();        // el cursor queda donde se unen
            previous.append(lines.get(row));
            lines.remove(row);
            row--;
            modified = true;
        }
    }

    // true si el usuario quiere guardar, false si no
    private boolean askSave() {
        console.moveCursor(console.getHeight(), 1);
        console.print("\033[2K");           // borrar la barra de abajo
        console.print(console.getColoredText(" ¿Guardar cambios? (s/n): ", TextColor.YELLOW));

        while (true) {
            KeyEnum key = console.readKey();
            if (key == KeyEnum.CHAR) {
                char c = Character.toLowerCase(console.getLastChar());
                if (c == 's') {
                    return true;
                }
                if (c == 'n') {
                    return false;
                }
            }
            // se ignoran otras teclas
        }
    }

    // [Hola, Mundo] se convierte en "Hola\nMundo"
    private String getText() {
        return String.join("\n", lines);
    }
}
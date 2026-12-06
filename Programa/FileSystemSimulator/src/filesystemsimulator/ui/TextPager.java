package filesystemsimulator.ui;

import org.jline.terminal.Attributes;

import filesystemsimulator.ui.Console.KeyEnum;

public class TextPager {
    private Console console;

    public TextPager(Console console) {
        this.console = console;
    }

    // muestra el texto de a pantallas; se sale con q
    public void show(String title, String text) {
        String[] lines = text.replace("\r", "").split("\n");
        int topLineVisible = 0; // ubicacion actual de la primera linea visible

        Attributes original = console.enterRawMode();
        try {
            while (true) {
                // cantidad de lineas visibles en la pantalla, menos 1 para la barra de abajo
                int visible = Math.max(1, console.getHeight() - 1);
                int maxTop = Math.max(0, lines.length - visible);
                if (topLineVisible > maxTop) {
                    topLineVisible = maxTop;
                }

                draw(title, lines, topLineVisible, visible);

                KeyEnum key = console.readKey();
                if (key == KeyEnum.CHAR) {
                    char c = Character.toLowerCase(console.getLastChar());
                    if (c == 'q') {
                        return; // salir
                    }
                    if (c == ' ') {
                        topLineVisible += visible; // una pagina entera
                    }
                } else if (key == KeyEnum.DOWN || key == KeyEnum.ENTER) {
                    topLineVisible++;
                } else if (key == KeyEnum.UP && topLineVisible > 0) {
                    topLineVisible--;
                }
            }
        } finally {
            console.terminal.setAttributes(original);
            console.clearScreen();
        }
    }

    private void draw(String title, String[] lines, int topLineVisible, int visible) {
        int width = console.getWidth();
        console.clearScreen();

        for (int i = 0; i < visible; i++) {
            int index = topLineVisible + i;
            if (index >= lines.length) {
                break;
            }
            String line = lines[index];
            if (line.length() > width) {
                line = line.substring(0, width);
            }
            console.moveCursor(i + 1, 1);
            console.print(line);
        }

        // barra de abajo
        int last = Math.min(topLineVisible + visible, lines.length);
        String bar = " " + title + " (lineas " + (topLineVisible + 1) + "-" + last + " de " + lines.length + ")"
                + "    flechas: mover    espacio: pagina  q: salir ";
        console.moveCursor(console.getHeight(), 1);
        console.print("\033[7m" + bar + "\033[0m"); // 7 = invertir colores, 0 = volver a normal
    }
}
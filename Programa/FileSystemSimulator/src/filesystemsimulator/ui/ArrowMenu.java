package filesystemsimulator.ui;

import filesystemsimulator.ui.Console.TextColor;

public class ArrowMenu {
    Console console;

    public ArrowMenu(Console console) {
        this.console = console;
    }

    public int displayMenu(String title, String[] options) {
        int selectedIndex = 0;
        int linesDrawn = options.length + 4;
        boolean firstTime = true;
        TextColor textColor = TextColor.CYAN;

        while (true) {
            if (!firstTime) {
                console.clearLines(linesDrawn);  // borrar solo el menu anterior
            }
            firstTime = false;

            console.println("");  // espacio antes del menu
            console.println(console.getColoredText(title, textColor));
            for (int i = 0; i < options.length; i++) {
                if (i == selectedIndex) {
                    console.println(console.getColoredText("> " + options[i], textColor));
                } else {
                    console.println("  " + options[i]);
                }
            }
            console.println("");
            console.println("[flechas] mover    [Enter] seleccionar    [Esc] salir");

            Console.KeyEnum key = console.readKey();
            switch (key) {
                case UP:
                    selectedIndex = (selectedIndex - 1 + options.length) % options.length;
                    break;
                case DOWN:
                    selectedIndex = (selectedIndex + 1) % options.length;
                    break;
                case ENTER:
                    console.clearLines(linesDrawn); // quitar el menu
                    console.println(console.getColoredText(title, textColor) + " " + options[selectedIndex]);  // dejar lo elegido
                    //console.println("Seleccionado: " + options[selectedIndex]);
                    return selectedIndex;
                case ESCAPE:
                    console.clearLines(linesDrawn);
                    return -1;
                default:
                    break;  // otra tecla: se redibuja igual
            }
        }
    }
}

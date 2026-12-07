package filesystemsimulator.commands;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.FileSystem;
import filesystemsimulator.fs.Formatter;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.ArrowMenu;
import filesystemsimulator.ui.Console.TextColor;
import java.io.File;

public class FormatCommand implements Command {

    private static final int MIN_PASSWORD_LENGTH = 6;

    @Override
    public String getHelp() {
        return "Crea y configura un nuevo sistema de archivos.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (session.fs != null) {
            session.console.printError("Ya hay un disco abierto. Para crear otro, salga con exit y ejecute el programa sin disco");
            return;
        }
        TextColor questionColor = TextColor.CYAN;
        ArrowMenu arrowMenu = new ArrowMenu(session.console);

        // nombre del disco 
        String diskName = "";
        while (true) {
            String input = session.console.readLine(session.console.getColoredText("Ingrese el nombre del disco (default: myDisk): ", questionColor));
            if (input == null) { // ctrl+c
                session.console.printError("Formateado cancelado.");
                if (session.fs == null) session.exit();
                return;
            }
            diskName = input.trim();

            if (diskName.isEmpty()) {
                diskName = "myDisk";
            }

            // quitar el .fs si lo escribio, se agrega al final
            if (diskName.endsWith(".fs")) {
                diskName = diskName.substring(0, diskName.length() - 3);
            }

            if (diskName.length() > 16) {
                session.console.printError("El nombre no puede tener mas de 16 caracteres.");
                continue;
            }
            if (!diskName.matches("[a-zA-Z0-9_-]+")) {
                session.console.printError("El nombre solo puede tener letras, numeros, _ y -");
                continue;
            }

            // si ya existe, preguntar si lo sobrescribe
            File file = new File(diskName + ".fs");
            if (file.exists()) {
                String[] overwriteOptions = {"No, elegir otro nombre", "Si, sobrescribir"};
                int overwriteSelect = arrowMenu.displayMenu("El disco " + diskName + ".fs ya existe:", overwriteOptions);
                if (overwriteSelect == -1) {
                    session.console.printError("Formateado cancelado.");
                    session.exit();
                    return;
                }
                if (overwriteSelect == 0) {
                    continue; // volver a pedir el nombre
                }
            }
            break;
        }

        // tamaño del disco 
        int diskSizeKB = 1024; // tamaño en KB
        String[] sizeOptions = {"256 KB", "512 KB", "1 MB", "5 MB", "10 MB", "Otro..."};
        int diskSizeSelect = arrowMenu.displayMenu("Seleccione el tamaño del disco:", sizeOptions);

        switch (diskSizeSelect) {
            case -1:
                session.console.printError("Formateado cancelado.");
                session.exit();
                return;
            case 0:
                diskSizeKB = 256;
                break;
            case 1:
                diskSizeKB = 512;
                break;
            case 2:
                diskSizeKB = 1024;
                break;
            case 3:
                diskSizeKB = 5 * 1024;
                break;
            case 4:
                diskSizeKB = 10 * 1024;
                break;
            case 5:
                // pedir hasta que meta un numero valido
                while (true) {
                    String customInput = session.console.readLine(session.console.getColoredText("Ingrese el tamaño del disco en KB (minimo: 256, maximo: 20480): ", questionColor));
                    if (customInput == null) { // ctrl+c
                        session.console.printError("Formateado cancelado.");
                        if (session.fs == null) session.exit();
                        return;
                    }
                    String customSizeStr = customInput.trim();

                    try {
                        diskSizeKB = Integer.parseInt(customSizeStr);
                    } catch (NumberFormatException e) {
                        session.console.printError("Debe ingresar un numero.");
                        continue;
                    }
                    if (diskSizeKB < 256 || diskSizeKB > 20480) {
                        session.console.printError("El tamaño debe estar entre 256 KB y 20480 KB (20 MB).");
                        continue;
                    }
                    break;
                }
                break;
        }


        // tamaño del bloque
        int blockSize = 1024; // tamaño en bytes
        String[] blockSizeOptions = {"512 B", "1 KB", "2 KB", "4 KB", "8 KB"};
        int[] blockSizeValues = {512, 1024, 2048, 4096, 8192};

        while (true) {
            int blockSizeSelect = arrowMenu.displayMenu("Seleccione el tamaño del bloque:", blockSizeOptions);
            if (blockSizeSelect == -1) {
                session.console.printError("Formateado cancelado.");
                session.exit();
                return;
            }
            blockSize = blockSizeValues[blockSizeSelect];

            // el disco tiene que tener suficientes bloques para las estructuras y los datos
            int totalBlocks = (diskSizeKB * 1024) / blockSize;
            if (totalBlocks < 64) { // REVISAR DESPUES
                session.console.printError("Con ese tamaño de bloque el disco solo tendria " + totalBlocks + " bloques. Elija un bloque mas pequeño.");
                continue;
            }
            break;
        }


        // estrategia de asignación
        String[] assignmentOptions = {"Contigua", "Enlazada", "Indexada"};
        int assignmentStrategy = arrowMenu.displayMenu("Seleccione la estrategia de asignación:", assignmentOptions);
        if (assignmentStrategy == -1) {
            session.console.printError("Formateado cancelado.");
            session.exit();
            return;
        }
        // 0: Contigua, 1: Enlazada, 2: Indexada


        // resumen y confirmación
        int totalBlocks = (diskSizeKB * 1024) / blockSize;
        session.console.println("");
        session.console.println(session.console.getColoredText("Resumen:", TextColor.YELLOW));
        session.console.println("  Disco ............... " + diskName + ".fs");
        session.console.println("  Tamaño .............. " + diskSizeKB + " KB");
        session.console.println("  Bloque .............. " + blockSize + " bytes");
        session.console.println("  Total de bloques .... " + totalBlocks);
        session.console.println("  Estrategia .......... " + assignmentOptions[assignmentStrategy]);

        String[] confirmOptions = {"Formatear", "Cancelar"};
        int confirmSelect = arrowMenu.displayMenu("¿Desea continuar?", confirmOptions);
        if (confirmSelect != 0) { // cancelar o ESC
            if (session.fs == null) session.exit(); 
            else session.console.printError("Formateado cancelado.");
            return;
        }

        // contraseña de root: se pide dos veces y se repite hasta que coincidan
        String rootPassword;
        while (true) {
            rootPassword = session.console.readPassword("Ingrese la contraseña de root (minimo " + MIN_PASSWORD_LENGTH + " caracteres): ");
            if (rootPassword == null) { // Ctrl+C / Ctrl+D
                session.console.printError("Formateado cancelado.");
                session.exit();
                return;
            }
            if (rootPassword.length() < MIN_PASSWORD_LENGTH) {
                session.console.printError("La contraseña debe tener al menos " + MIN_PASSWORD_LENGTH + " caracteres.");
                continue;
            }

            String confirmPassword = session.console.readPassword("Confirme la contraseña de root: ");
            if (confirmPassword == null) {
                session.console.printError("Formateado cancelado.");
                session.exit();
                return;
            }
            if (!rootPassword.equals(confirmPassword)) {
                session.console.printError("Las contraseñas no coinciden. Intente de nuevo.");
                continue;
            }
            break;
        }

        // creación del disco PENDIENTE
        try {
            Disk disk = Formatter.format(diskName, diskSizeKB, blockSize, (byte) assignmentStrategy, rootPassword);
            disk.close();
            session.fs = FileSystem.mount(diskName + ".fs");
            session.setDiskName(diskName);
            session.user = session.fs.getUserTable().findByUid((short) 0);
            session.goHome();
        } catch (Exception e) {
            session.console.printError("Error al crear el disco: " + e.getMessage());
            session.exit();
            return;
        }

        session.console.println(session.console.getColoredText("Disco formateado exitosamente.\n", TextColor.GREEN));
    }

    @Override
    public boolean managesOwnLock() {
        return true;
    }
}
package filesystemsimulator.commands;


import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.HexDump;

public class ViewBlockCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra el contenido de un bloque del disco.";
    }

    @Override
    public void execute(Session session, String[] args) {
        // Implementación del comando para ver un bloque específico del disco
        // si no hay numero o no es valido, mostrar error
       if (args.length < 1) {
            session.console.printError("Debe especificar el número de bloque a visualizar.");
            return;
        }
        int blockNumber;
        try {
            blockNumber = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            session.console.printError("El número de bloque debe ser un entero válido.");
            return;
        }

        
        byte[] bytes;
        try {
            bytes = session.fs.getDisk().readBlock(blockNumber);
        } catch (Exception e) {
            session.console.printError("Error al leer el bloque: " + e.getMessage());
            return;
        }
        session.console.println(HexDump.format(bytes, blockNumber));
    }
    
}

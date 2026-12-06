package filesystemsimulator.commands;

import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.StructPrinter;

public class ViewMapCommand implements Command {
    @Override
    public String getHelp() {
        return "Muestra el mapa de bloques del sistema de archivos.";
    }

    @Override
    public void execute(Session session, String[] args) {
        Bitmap bitmap = session.fs.getBitmap();
        session.console.println(StructPrinter.printBlockMap(bitmap, session.fs.getDisk().getTotalBlocks()));
        
    }


}
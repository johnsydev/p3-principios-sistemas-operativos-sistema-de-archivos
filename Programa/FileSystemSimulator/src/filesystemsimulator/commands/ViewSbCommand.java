package filesystemsimulator.commands;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.StructPrinter;

public class ViewSbCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra información sobre el superbloque.";
    }

    @Override
    public void execute(Session session, String[] args)  {
        Disk disk = session.fs.getDisk();
        Superblock superblock;
        try {
            superblock = Superblock.fromBytes(disk.readBlock(1));
        } catch (Exception e) {
            session.console.printError("Error al leer el superbloque: " + e.getMessage());
            return;
        }
        session.console.println(StructPrinter.printSuperblock(superblock));
    }
        
    }

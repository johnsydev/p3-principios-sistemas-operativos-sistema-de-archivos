/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package filesystemsimulator;

import filesystemsimulator.fs.FileSystem;
import filesystemsimulator.shell.Session;
import filesystemsimulator.shell.Shell;
import filesystemsimulator.ui.Console;

/**
 *
 * @author johns
 */
public class FileSystemSimulator {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) throws Exception {
        Console console = new Console();
        FileSystem fs = null;
        String nombreOriginal = null;
        if (args.length > 0) {
            String nombrefs = args[0];
            
            if (!nombrefs.endsWith(".fs")) {
                nombreOriginal = nombrefs;
                nombrefs += ".fs";
            } else nombreOriginal = nombrefs.substring(0, nombrefs.length() - 3);
            
            
            try {
                fs = FileSystem.mount(nombrefs);
            } catch (Exception e) {
                console.printError("Error al montar el disco: " + e.getMessage());
                return;
            }

            fs.getDisk().lock();   // limpiar la tabla de abiertos con el candado
            fs.getOpenFileTable().cleanDead();
            fs.getDisk().unlock();
            
        }
        
        Session session = new Session(console);
        session.setFileSystem(fs);
        session.setDiskName(nombreOriginal);
        Shell shell = new Shell(session);
        shell.run();
    }
    
}

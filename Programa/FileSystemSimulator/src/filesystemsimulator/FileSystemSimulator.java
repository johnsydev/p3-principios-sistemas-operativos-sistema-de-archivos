/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package filesystemsimulator;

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
        Session session = new Session(console);
        Shell shell = new Shell(session);
        shell.run();
    }
    
}

package filesystemsimulator.shell;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.ui.Console;

public class Session {
    public Console console;
    public Disk disk;
    public String diskName;
    private boolean running;

    public Session(Console console) {
        this.console = console;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public boolean isRunning() {
        return running;
    }

    public void exit() {
        this.running = false;
    }

    public void setDisk(Disk disk) {
        this.disk = disk;
    }

    public void setDiskName(String diskName) {
        this.diskName = diskName;
    }
}

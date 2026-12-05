package filesystemsimulator.shell;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.FileSystem;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.ui.Console;

public class Session {
    public Console console;
    
    public FileSystem fs;
    public User user;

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

   

    public void setFileSystem(FileSystem fs) {
        this.fs = fs;
    }

    public Disk getDisk() {
        return fs != null ? fs.getDisk() : null;
    }

    public FileSystem getFileSystem() {
        return fs;
    }

    public void setDiskName(String diskName) {
        this.diskName = diskName;
    }
}

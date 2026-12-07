package filesystemsimulator.shell;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.FileSystem;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.ui.Console;

public class Session {
    public Console console;
    
    public FileSystem fs;
    public User user;

    public String diskName;
    private boolean running;

    private int currentDirectoryInode;
    private String currentDirectoryPath = "";

    // PID de esta terminal 
    private final long pid = ProcessHandle.current().pid();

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

    public void goHome() throws Exception {
        String name = user.getUsername().trim();

        String homePath;
        if (name.equals("root")) {
            homePath = "/root";
        } else {
            homePath = "/user/" + name;
        }

        this.currentDirectoryInode = fs.getPathResolver().resolve(homePath, Superblock.getRootInode(), this.user);
        this.currentDirectoryPath = homePath;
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

    public void setCurrentDirectoryInode(int inode) {
        this.currentDirectoryInode = inode;
    }

    public int getCurrentDirectoryInode() {
        return currentDirectoryInode;
    }

    public void setCurrentDirectoryPath(String path) {
        this.currentDirectoryPath = path;
    }

    public String getCurrentDirectoryPath() {
        return currentDirectoryPath;
    }

    public long getPid() {
        return pid;
    }
}
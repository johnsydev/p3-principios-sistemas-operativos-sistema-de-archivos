package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public interface Command {
    String getHelp();
    void execute(Session session, String[] args);
    default boolean managesOwnLock() {
        return false;
    }
}

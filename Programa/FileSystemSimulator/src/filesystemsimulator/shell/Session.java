package filesystemsimulator.shell;

import filesystemsimulator.ui.Console;

public class Session {
    public Console console;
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
}

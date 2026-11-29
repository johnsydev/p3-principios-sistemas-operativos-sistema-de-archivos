package filesystemsimulator.shell;

public class Shell {
    private Session session;
    private boolean running;

    public Shell(Session session) {
        this.session = session;
        this.running = true;
    }

    public void run() {
        String userName = "user";
        String currentDirectory = "";
        String currentFS = "myDisk";
        String prompt = userName + "@" + currentFS + "> ";
        if (!currentDirectory.isEmpty()) {
            prompt = userName + "@" + currentFS + ":" + currentDirectory + "> ";
        }
        while (running) {
            String input = session.console.readCommand(prompt);
            if (input.equalsIgnoreCase("exit")) {
                running = false;
            } else {
                session.console.printError("Comando no reconocido: " + input);
            }
        }
    }
}

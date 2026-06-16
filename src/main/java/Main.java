import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        // Render the initial shell prompt
        System.out.print("$ ");
        System.out.flush();

        StringBuilder currentInput = new StringBuilder();
        InputStream in = System.in;

        while (true) {
            int ch = in.read();

            // End of stream
            if (ch == -1) {
                break;
            }

            // Handle Tab Key (ASCII 9)
            if (ch == 9) {
                String inputStr = currentInput.toString();
                
                // 1. Extract the partial filename token after the last space
                int lastSpaceIndex = inputStr.lastIndexOf(' ');
                String prefix = (lastSpaceIndex == -1) ? inputStr : inputStr.substring(lastSpaceIndex + 1);

                // 2. Scan the current working directory for target files
                File currentDir = new File(".");
                File[] files = currentDir.listFiles();
                List<String> matches = new ArrayList<>();

                if (files != null) {
                    for (File file : files) {
                        if (file.getName().startsWith(prefix)) {
                            matches.add(file.getName());
                        }
                    }
                }

                // 3. Autocomplete only if there is exactly ONE clear match
                if (matches.size() == 1) {
                    String matchedFilename = matches.get(0);
                    
                    // Deduce the string segment left to be typed
                    String remainingPart = matchedFilename.substring(prefix.length()) + " ";
                    
                    // Register the completion tracking internally
                    currentInput.append(remainingPart);
                    
                    // Flush the completion directly out to the runner interface
                    System.out.print(remainingPart);
                    System.out.flush();
                } else {
                    // Ambiguous or 0 results -> ring terminal bell alert
                    System.out.print("\u0007");
                    System.out.flush();
                }
                continue;
            }

            // Handle Newline / Carriage Return Execution (ASCII 10 or 13)
            if (ch == '\n' || ch == '\r') {
                System.out.print("\n");
                System.out.flush();
                
                String commandLine = currentInput.toString().trim();

                if (!commandLine.isEmpty()) {
                    processCommand(commandLine);
                }

                // Clean the buffer sequence for the next line execution
                currentInput.setLength(0);
                System.out.print("$ ");
                System.out.flush();
                continue;
            }

            // Echo typical keystroke inputs
            currentInput.append((char) ch);
            System.out.print((char) ch);
            System.out.flush();
        }
    }

    /**
     * Handles routing commands or emitting errors when they are missing.
     */
    private static void processCommand(String commandLine) {
        if (commandLine.equals("exit 0")) {
            System.exit(0);
        } else {
            String[] parts = commandLine.split(" ", 2);
            String command = parts[0];
            System.out.println(command + ": command not found");
        }
    }
}
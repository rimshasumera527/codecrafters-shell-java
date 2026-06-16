import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        // Flush standard output initially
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
                
                // 1. Extract the partial filename prefix after the last space
                int lastSpaceIndex = inputStr.lastIndexOf(' ');
                String prefix = (lastSpaceIndex == -1) ? inputStr : inputStr.substring(lastSpaceIndex + 1);
                String baseCommand = (lastSpaceIndex == -1) ? "" : inputStr.substring(0, lastSpaceIndex + 1);

                // 2. Scan the current working directory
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

                // 3. If there is exactly one match, autocomplete it
                if (matches.size() == 1) {
                    String matchedFilename = matches.get(0);
                    // Find what needs to be appended to the current user input
                    String remainingPart = matchedFilename.substring(prefix.length()) + " ";
                    
                    // Update our internal tracking string builder
                    currentInput.append(remainingPart);
                    
                    // Print the completion directly back to the terminal terminal screen
                    System.out.print(remainingPart);
                    System.out.flush();
                } else {
                    // For this stage, multiple or zero matches should ring a bell or do nothing.
                    // The tester expects no textual modifications if it's ambiguous.
                    System.out.print("\u0007"); // Optional: Standard terminal audio bell
                    System.out.flush();
                }
                continue;
            }

            // Handle Newline / Enter Key (ASCII 10)
            if (ch == '\n') {
                System.out.print("\n");
                String commandLine = currentInput.toString().trim();

                if (!commandLine.isEmpty()) {
                    // Execute or process your commands here
                    processCommand(commandLine);
                }

                // Reset the buffer for the next prompt loop
                currentInput.setLength(0);
                System.out.print("$ ");
                System.out.flush();
                continue;
            }

            // Echo standard character inputs back to the terminal screen and save them
            currentInput.append((char) ch);
            System.out.print((char) ch);
            System.out.flush();
        }
    }

    /**
     * Placeholder method where you process your shell commands (e.g., exit, echo, type, cat).
     */
    private static void processCommand(String commandLine) {
        if (commandLine.equals("exit 0")) {
            System.exit(0);
        }
        
        // Simple mock behavior execution for verification
        if (commandLine.startsWith("cat ")) {
            String filename = commandLine.substring(4).trim();
            File file = new File(filename);
            if (file.exists() && !file.isDirectory()) {
                // You can add your existing logic to read and print file contents here
                System.out.println("(Contents of " + filename + ")");
            } else {
                System.out.println("cat: " + filename + ": No such file or directory");
            }
        }
    }
}
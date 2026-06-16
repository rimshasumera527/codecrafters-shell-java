import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        // Clear standard output initially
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
                
                // 1. Extract the text after the last space (the partial filename prefix)
                int lastSpaceIndex = inputStr.lastIndexOf(' ');
                String prefix = (lastSpaceIndex == -1) ? inputStr : inputStr.substring(lastSpaceIndex + 1);

                // 2. Scan the current working directory for matching files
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

                // 3. If there is exactly ONE match, autocomplete it
                if (matches.size() == 1) {
                    String matchedFilename = matches.get(0);
                    
                    // Deduce what part of the filename needs to be printed/appended
                    // e.g., if prefix is "pear-" and file is "pear-8.txt", remaining is "8.txt "
                    String remainingPart = matchedFilename.substring(prefix.length()) + " ";
                    
                    // Append it to our local input tracker
                    currentInput.append(remainingPart);
                    
                    // Directly echo the completed part back to the terminal
                    System.out.print(remainingPart);
                    System.out.flush();
                } else {
                    // 0 or multiple matches: match nothing or ring standard terminal bell
                    System.out.print("\u0007");
                    System.out.flush();
                }
                continue;
            }

            // Handle Enter/Newline Key (ASCII 10)
            if (ch == '\n') {
                System.out.print("\n");
                String commandLine = currentInput.toString().trim();

                if (!commandLine.isEmpty()) {
                    processCommand(commandLine);
                }

                // Reset buffer for the next prompt loop
                currentInput.setLength(0);
                System.out.print("$ ");
                System.out.flush();
                continue;
            }

            // Echo regular characters back to terminal screen and append to input tracker
            currentInput.append((char) ch);
            System.out.print((char) ch);
            System.out.flush();
        }
    }

    /**
     * Standard built-in command execution block
     */
    private static void processCommand(String commandLine) {
        if (commandLine.equals("exit 0")) {
            System.exit(0);
        } else {
            // Split up command execution safely depending on your previous stages
            String[] parts = commandLine.split(" ", 2);
            String command = parts[0];
            System.out.println(command + ": command not found");
        }
    }
}
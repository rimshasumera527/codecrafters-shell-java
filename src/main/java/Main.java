import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            String trimmedInput = input.trim();

            if (trimmedInput.isEmpty()) {
                continue;
            }

            // Split the input into the command and its arguments safely
            String[] tokens = trimmedInput.split("\\s+");
            String command = tokens[0];

            // 1. Handle "exit" Builtin
            if (command.equals("exit")) {
                break;
            }

            // 2. Handle "echo" Builtin
            else if (command.equals("echo")) {
                String arguments = trimmedInput.substring(4).trim();
                System.out.println(arguments);
            }

            // 3. Handle "type" Builtin
            else if (command.equals("type")) {
                String commandToCheck = trimmedInput.substring(4).trim();
                
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    String executablePath = getExecutablePath(commandToCheck);
                    if (executablePath != null) {
                        System.out.println(commandToCheck + " is " + executablePath);
                    } else {
                        System.out.println(commandToCheck + ": not found");
                    }
                }
            }

            // 4. Handle External Program Execution
            else {
                String executablePath = getExecutablePath(command);
                
                if (executablePath != null) {
                    // Build the complete command array to execute
                    List<String> commandWithArgs = new ArrayList<>();
                    // CRITICAL: Pass the command name itself as Arg #0, not the full path!
                    commandWithArgs.add(command); 
                    
                    for (int i = 1; i < tokens.length; i++) {
                        commandWithArgs.add(tokens[i]);
                    }

                    // Run the external program
                    ProcessBuilder pb = new ProcessBuilder(commandWithArgs);
                    pb.redirect some inheritIO(); // Redirects program outputs directly to our shell console
                    
                    try {
                        Process process = pb.start();
                        process.waitFor(); // Wait for the program to finish executing before prompting again
                    } catch (Exception e) {
                        System.out.println(command + ": command not found");
                    }
                } else {
                    System.out.println(input + ": command not found");
                }
            }
        }
    }

    // Helper method to look up executables in the PATH environment variable
    private static String getExecutablePath(String command) {
        String pathVariable = System.getenv("PATH");
        if (pathVariable != null) {
            String[] directories = pathVariable.split(File.pathSeparator);
            for (String dir : directories) {
                File file = new File(dir, command);
                if (file.exists() && file.canExecute()) {
                    return file.getAbsolutePath();
                }
            }
        }
        return null;
    }
}
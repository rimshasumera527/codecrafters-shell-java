import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            String trimmedInput = input.trim();

            if (trimmedInput.equals("exit")) {
                break;
            }

            else if (trimmedInput.startsWith("echo ")) {
                String arguments = trimmedInput.substring(5);
                System.out.println(arguments);
            }

            else if (trimmedInput.startsWith("type ")) {
                String commandToCheck = trimmedInput.substring(5).trim();
                
                // 1. First check if it's a known builtin
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    // 2. If not a builtin, look it up in the PATH environment variable
                    String pathVariable = System.getenv("PATH");
                    boolean found = false;

                    if (pathVariable != null) {
                        // Split directories using the OS-agnostic path separator (':' on Linux, ';' on Windows)
                        String[] directories = pathVariable.split(File.pathSeparator);

                        for (String dir : directories) {
                            File file = new File(dir, commandToCheck);
                            
                            // Check if file exists and has execute permissions
                            if (file.exists() && file.canExecute()) {
                                System.out.println(commandToCheck + " is " + file.getAbsolutePath());
                                found = true;
                                break; // Stop searching once the first match is found
                            }
                        }
                    }

                    // 3. If it wasn't found in any PATH directory, print not found
                    if (!found) {
                        System.out.println(commandToCheck + ": not found");
                    }
                }
            }

            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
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

            // 3. Handle "pwd" Builtin
            else if (command.equals("pwd")) {
                String currentWorkingDirectory = System.getProperty("user.dir");
                System.out.println(currentWorkingDirectory);
            }

            // 4. Handle "cd" Builtin
            else if (command.equals("cd")) {
                String targetPathStr = trimmedInput.substring(2).trim();

                // Handle the home directory shortcut (~)
                if (targetPathStr.equals("~") || targetPathStr.startsWith("~" + File.separator) || targetPathStr.startsWith("~/")) {
                    String homeDir = System.getenv("HOME");
                    if (targetPathStr.equals("~")) {
                        targetPathStr = homeDir;
                    } else {
                        targetPathStr = homeDir + targetPathStr.substring(1);
                    }
                }

                // Resolve path cleanly (handles relative tracks like `./` and `../`)
                Path currentDir = Paths.get(System.getProperty("user.dir"));
                Path targetPath = currentDir.resolve(targetPathStr).normalize();
                File targetDirectory = targetPath.toFile();

                // Verify the directory exists and is a directory before changing
                if (targetDirectory.exists() && targetDirectory.isDirectory()) {
                    System.setProperty("user.dir", targetDirectory.getAbsolutePath());
                } else {
                    System.out.println("cd: " + targetPathStr + ": No such file or directory");
                }
            }

            // 5. Handle "type" Builtin
            else if (command.equals("type")) {
                String commandToCheck = trimmedInput.substring(4).trim();
                
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type") ||
                    commandToCheck.equals("pwd")  ||
                    commandToCheck.equals("cd")) { // Updated to include cd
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

            // 6. Handle External Program Execution
            else {
                String executablePath = getExecutablePath(command);
                
                if (executablePath != null) {
                    List<String> commandWithArgs = new ArrayList<>();
                    commandWithArgs.add(command); 
                    
                    for (int i = 1; i < tokens.length; i++) {
                        commandWithArgs.add(tokens[i]);
                    }

                    ProcessBuilder pb = new ProcessBuilder(commandWithArgs);
                    
                    // CRITICAL: Ensure external programs run inside our mutated working directory!
                    pb.directory(new File(System.getProperty("user.dir")));
                    pb.inheritIO(); 
                    
                    try {
                        Process process = pb.start();
                        process.waitFor(); 
                    } catch (Exception e) {
                        System.out.println(command + ": command not found");
                    }
                } else {
                    System.out.println(input + ": command not found");
                }
            }
        }
    }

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
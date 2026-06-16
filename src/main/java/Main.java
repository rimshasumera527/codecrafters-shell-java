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

            // --- New "type" builtin implementation ---
            else if (trimmedInput.startsWith("type ")) {
                String commandToCheck = trimmedInput.substring(5).trim();
                
                // Check if the command is one of our known builtins
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type")) {
                    System.out.println(commandToCheck + " is a shell builtin");
                } else {
                    System.out.println(commandToCheck + ": not found");
                }
            }

            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}
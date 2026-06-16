import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();

            // Clean the input to avoid issues with hidden trailing whitespaces
            String trimmedInput = input.trim();

            // 1. Check for the "exit" builtin
            if (trimmedInput.equals("exit")) {
                break;
            }

            // 2. Check for the "echo" builtin
            else if (trimmedInput.startsWith("echo ")) {
                // Extract everything after "echo " (index 5 onwards)
                String arguments = trimmedInput.substring(5);
                System.out.println(arguments);
            }

            // 3. Fallback for invalid commands
            else {
                System.out.println(input + ": command not found");
            }
        }
    }
}
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        // The infinite loop keeps the REPL running until the process is killed
        while (true) {
            // 1. Read: Display the prompt and wait for user input
            System.out.print("$ ");
            String input = scanner.nextLine();

            // 2. Eval & Print: For now, every command is invalid
            System.out.println(input + ": command not found");
            
            // 3. Loop: The block repeats, printing '$ ' again
        }
    }
}
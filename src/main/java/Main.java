import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();

            // 1. Clean the input and check for the "exit" command FIRST
            if (input.trim().equals("exit")) {
                break; // Break the loop to exit the program immediately
            }

            // 2. Only print "command not found" if it wasn't a builtin like exit
            System.out.println(input + ": command not found");
        }
    }
}
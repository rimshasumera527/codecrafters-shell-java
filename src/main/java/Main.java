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

            // Parse the command line safely, handling double-quote backslash escaping rules
            List<String> tokens = parseCommandLine(trimmedInput);
            if (tokens.isEmpty()) {
                continue;
            }
            
            String command = tokens.get(0);

            // 1. Handle "exit" Builtin
            if (command.equals("exit")) {
                break;
            }

            // 2. Handle "echo" Builtin
            else if (command.equals("echo")) {
                List<String> argsList = tokens.subList(1, tokens.size());
                System.out.println(String.join(" ", argsList));
            }

            // 3. Handle "pwd" Builtin
            else if (command.equals("pwd")) {
                String currentWorkingDirectory = System.getProperty("user.dir");
                System.out.println(currentWorkingDirectory);
            }

            // 4. Handle "cd" Builtin
            else if (command.equals("cd")) {
                String targetPathStr = tokens.size() > 1 ? tokens.get(1) : "~";

                if (targetPathStr.equals("~") || targetPathStr.startsWith("~" + File.separator) || targetPathStr.startsWith("~/")) {
                    String homeDir = System.getenv("HOME");
                    if (targetPathStr.equals("~")) {
                        targetPathStr = homeDir;
                    } else {
                        targetPathStr = homeDir + targetPathStr.substring(1);
                    }
                }

                Path currentDir = Paths.get(System.getProperty("user.dir"));
                Path targetPath = currentDir.resolve(targetPathStr).normalize();
                File targetDirectory = targetPath.toFile();

                if (targetDirectory.exists() && targetDirectory.isDirectory()) {
                    System.setProperty("user.dir", targetDirectory.getAbsolutePath());
                } else {
                    System.out.println("cd: " + targetPathStr + ": No such file or directory");
                }
            }

            // 5. Handle "type" Builtin
            else if (command.equals("type")) {
                if (tokens.size() < 2) {
                    continue;
                }
                String commandToCheck = tokens.get(1);
                
                if (commandToCheck.equals("echo") || 
                    commandToCheck.equals("exit") || 
                    commandToCheck.equals("type") ||
                    commandToCheck.equals("pwd")  ||
                    commandToCheck.equals("cd")) {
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
                    ProcessBuilder pb = new ProcessBuilder(tokens);
                    pb.directory(new File(System.getProperty("user.dir")));
                    pb.inheritIO(); 
                    
                    try {
                        Process process = pb.start();
                        process.waitFor(); 
                    } catch (Exception e) {
                        System.out.println(command + ": command not found");
                    }
                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

    // Parsing engine handling conditional backslash evaluation within double quotes
    private static List<String> parseCommandLine(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            // CASE 1: Backslash completely outside of quotes (unconditional escape)
            if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    i++; 
                    currentToken.append(input.charAt(i));
                    hasContent = true;
                } else {
                    currentToken.append(c);
                    hasContent = true;
                }
            } 
            // CASE 2: Backslash INSIDE double quotes (conditional escape)
            else if (c == '\\' && inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    // It ONLY escapes if followed by ", \, $, `, or newline
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') {
                        i++; // Consume the backslash
                        currentToken.append(nextChar); // Append the escaped character literally
                    } else {
                        // Otherwise, treat the backslash as a literal character
                        currentToken.append(c);
                    }
                    hasContent = true;
                } else {
                    currentToken.append(c);
                    hasContent = true;
                }
            } 
            else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasContent = true;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasContent = true;
            } else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0 || hasContent) {
                    tokens.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasContent = false;
                }
            } else {
                currentToken.append(c);
            }
        }

        if (currentToken.length() > 0 || hasContent) {
            tokens.add(currentToken.toString());
        }

        return tokens;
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
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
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

            // 1. Parse the command line into raw tokens safely
            List<String> rawTokens = parseCommandLine(trimmedInput);
            if (rawTokens.isEmpty()) {
                continue;
            }

            // 2. Check for stdout redirection ('>' or '1>')
            String redirectFile = null;
            List<String> tokens = new ArrayList<>();

            for (int i = 0; i < rawTokens.size(); i++) {
                String token = rawTokens.get(i);
                if ((token.equals(">") || token.equals("1>")) && i + 1 < rawTokens.size()) {
                    redirectFile = rawTokens.get(i + 1);
                    i++; // Skip the filename token too
                } else {
                    tokens.add(token);
                }
            }

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);

            // Set up redirection streams if requested
            PrintStream originalOut = System.out;
            PrintStream fileOut = null;
            if (redirectFile != null) {
                // Resolve the redirection file path relative to the current working directory
                File file = Paths.get(System.getProperty("user.dir")).resolve(redirectFile).toFile();
                // Ensure parent directories exist
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }
                fileOut = new PrintStream(new FileOutputStream(file, false)); // false = overwrite
                System.setOut(fileOut);
            }

            try {
                // 3. Handle Builtins & Commands with active stdout interception
                if (command.equals("exit")) {
                    break;
                }

                else if (command.equals("echo")) {
                    List<String> argsList = tokens.subList(1, tokens.size());
                    System.out.println(String.join(" ", argsList));
                }

                else if (command.equals("pwd")) {
                    String currentWorkingDirectory = System.getProperty("user.dir");
                    System.out.println(currentWorkingDirectory);
                }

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
                        // Crucial: cd errors go to stderr, not stdout redirection!
                        System.err.println("cd: " + targetPathStr + ": No such file or directory");
                    }
                }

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

                // 4. Handle External Execution Redirection
                else {
                    String executablePath = getExecutablePath(command);
                    
                    if (executablePath != null) {
                        ProcessBuilder pb = new ProcessBuilder(tokens);
                        pb.directory(new File(System.getProperty("user.dir")));
                        
                        // If redirecting, hook the process stdout to the file, leave stderr on console inheritIO
                        if (redirectFile != null) {
                            File file = Paths.get(System.getProperty("user.dir")).resolve(redirectFile).toFile();
                            pb.redirectOutput(ProcessBuilder.Redirect.to(file));
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                        } else {
                            pb.inheritIO();
                        }
                        
                        try {
                            Process process = pb.start();
                            process.waitFor(); 
                        } catch (Exception e) {
                            System.err.println(command + ": command not found");
                        }
                    } else {
                        System.err.println(command + ": command not found");
                    }
                }
            } finally {
                // 5. CRITICAL: Always clean up and reset System.out back to console terminal
                if (fileOut != null) {
                    fileOut.close();
                    System.setOut(originalOut);
                }
            }
        }
    }

    private static List<String> parseCommandLine(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasContent = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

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
            else if (c == '\\' && inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') {
                        i++; 
                        currentToken.append(nextChar); 
                    } else {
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
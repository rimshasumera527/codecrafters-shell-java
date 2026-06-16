import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        // 1. Enable raw terminal mode so we can capture <TAB> immediately without waiting for Enter
        setTerminalRawMode();

        Reader reader = new InputStreamReader(System.in);
        StringBuilder currentInputLine = new StringBuilder();

        while (true) {
            System.out.print("$ " + currentInputLine.toString());
            System.out.flush();

            // Read character by character
            int ch = reader.read();
            if (ch == -1) {
                break;
            }

            char c = (char) ch;

            // Handle Backspace (Ctrl+H or 127 ASCII)
            if (ch == 127 || ch == 8) {
                if (currentInputLine.length() > 0) {
                    currentInputLine.deleteCharAt(currentInputLine.length() - 1);
                    // Erase character from the terminal screen safely
                    System.out.print("\b \b");
                }
                // Clear the prompt line and refresh
                System.out.print("\r");
                continue;
            }

            // Handle Tab Key Autocompletion
            if (c == '\t') {
                String partial = currentInputLine.toString();
                
                // Clear the current printed line back to the prompt start marker
                System.out.print("\r");
                
                if ("echo".startsWith(partial) && !partial.isEmpty()) {
                    currentInputLine.setLength(0);
                    currentInputLine.append("echo ");
                } else if ("exit".startsWith(partial) && !partial.isEmpty()) {
                    currentInputLine.setLength(0);
                    currentInputLine.append("exit ");
                } else {
                    // Ring the system terminal bell if no match is found
                    System.out.print("\u0007"); 
                }
                continue;
            }

            // Handle Enter Key (Carriage Return / Newline)
            if (c == '\n' || c == '\r') {
                System.out.println(); // Print a clean newline on the screen
                String input = currentInputLine.toString();
                currentInputLine.setLength(0); // Reset buffer for the next prompt iteration

                String trimmedInput = input.trim();
                if (trimmedInput.isEmpty()) {
                    continue;
                }

                // Process the collected line using our previous shell core engine
                processCommand(trimmedInput);
                System.out.print("\r"); // Reset terminal cursor track
                continue;
            }

            // Echo the typed character back to the screen and save it to the buffer
            System.out.print(c);
            currentInputLine.append(c);
        }
    }

    // Helper method to execute commands (Stage 17 core logic preserved)
    private static void processCommand(String trimmedInput) throws Exception {
        List<String> rawTokens = parseCommandLine(trimmedInput);
        if (rawTokens.isEmpty()) return;

        String redirectStdoutFile = null;
        String redirectStderrFile = null;
        boolean appendStdout = false;
        boolean appendStderr = false;
        List<String> tokens = new ArrayList<>();

        for (int i = 0; i < rawTokens.size(); i++) {
            String token = rawTokens.get(i);
            if ((token.equals(">>") || token.equals("1>>")) && i + 1 < rawTokens.size()) {
                redirectStdoutFile = rawTokens.get(i + 1);
                appendStdout = true;
                i++; 
            } else if ((token.equals(">") || token.equals("1>")) && i + 1 < rawTokens.size()) {
                redirectStdoutFile = rawTokens.get(i + 1);
                appendStdout = false;
                i++; 
            } else if (token.equals("2>>") && i + 1 < rawTokens.size()) {
                redirectStderrFile = rawTokens.get(i + 1);
                appendStderr = true;
                i++;
            } else if (token.equals("2>") && i + 1 < rawTokens.size()) {
                redirectStderrFile = rawTokens.get(i + 1);
                appendStderr = false;
                i++; 
            } else {
                tokens.add(token);
            }
        }

        if (tokens.isEmpty()) return;
        String command = tokens.get(0);

        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        PrintStream fileOut = null;
        PrintStream fileErr = null;

        if (redirectStdoutFile != null) {
            File file = Paths.get(System.getProperty("user.dir")).resolve(redirectStdoutFile).toFile();
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            fileOut = new PrintStream(new FileOutputStream(file, appendStdout));
            System.setOut(fileOut);
        }

        if (redirectStderrFile != null) {
            File file = Paths.get(System.getProperty("user.dir")).resolve(redirectStderrFile).toFile();
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            fileErr = new PrintStream(new FileOutputStream(file, appendStderr));
            System.setErr(fileErr);
        }

        try {
            if (command.equals("exit")) {
                // Restore terminal back to default cooked mode cleanly before exit
                restoreTerminalCookedMode();
                System.exit(0);
            }
            else if (command.equals("echo")) {
                List<String> argsList = tokens.subList(1, tokens.size());
                System.out.println(String.join(" ", argsList));
            }
            else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            }
            else if (command.equals("cd")) {
                String targetPathStr = tokens.size() > 1 ? tokens.get(1) : "~";
                if (targetPathStr.equals("~") || targetPathStr.startsWith("~" + File.separator) || targetPathStr.startsWith("~/")) {
                    String homeDir = System.getenv("HOME");
                    targetPathStr = targetPathStr.equals("~") ? homeDir : homeDir + targetPathStr.substring(1);
                }
                Path currentDir = Paths.get(System.getProperty("user.dir"));
                Path targetPath = currentDir.resolve(targetPathStr).normalize();
                File targetDirectory = targetPath.toFile();

                if (targetDirectory.exists() && targetDirectory.isDirectory()) {
                    System.setProperty("user.dir", targetDirectory.getAbsolutePath());
                } else {
                    System.err.println("cd: " + targetPathStr + ": No such file or directory");
                }
            }
            else if (command.equals("type")) {
                if (tokens.size() < 2) return;
                String commandToCheck = tokens.get(1);
                if (commandToCheck.equals("echo") || commandToCheck.equals("exit") || commandToCheck.equals("type") || commandToCheck.equals("pwd") || commandToCheck.equals("cd")) {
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
            else {
                String executablePath = getExecutablePath(command);
                if (executablePath != null) {
                    ProcessBuilder pb = new ProcessBuilder(tokens);
                    pb.directory(new File(System.getProperty("user.dir")));
                    
                    if (redirectStdoutFile != null) {
                        File file = Paths.get(System.getProperty("user.dir")).resolve(redirectStdoutFile).toFile();
                        pb.redirectOutput(appendStdout ? ProcessBuilder.Redirect.appendTo(file) : ProcessBuilder.Redirect.to(file));
                    } else {
                        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                    }

                    if (redirectStderrFile != null) {
                        File file = Paths.get(System.getProperty("user.dir")).resolve(redirectStderrFile).toFile();
                        pb.redirectError(appendStderr ? ProcessBuilder.Redirect.appendTo(file) : ProcessBuilder.Redirect.to(file));
                    } else {
                        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                    }

                    pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                    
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
            if (fileOut != null) { fileOut.close(); System.setOut(originalOut); }
            if (fileErr != null) { fileErr.close(); System.setErr(originalErr); }
        }
    }

    // Configures the terminal environment into raw character capture mode
    private static void setTerminalRawMode() {
        try {
            String[] cmd = {"/bin/sh", "-c", "stty -icanon -echo min 1 < /dev/tty"};
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {
            // Silently fall back if execution workspace isn't a native TTY container
        }
    }

    // Restores standard terminal line rules
    private static void restoreTerminalCookedMode() {
        try {
            String[] cmd = {"/bin/sh", "-c", "stty sane < /dev/tty"};
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {
            // Fallback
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
                if (i + 1 < input.length()) { i++; currentToken.append(input.charAt(i)); hasContent = true; }
                else { currentToken.append(c); hasContent = true; }
            } 
            else if (c == '\\' && inDoubleQuotes) {
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') { i++; currentToken.append(nextChar); } 
                    else { currentToken.append(c); }
                    hasContent = true;
                } else { currentToken.append(c); hasContent = true; }
            } 
            else if (c == '\'' && !inDoubleQuotes) { inSingleQuotes = !inSingleQuotes; hasContent = true; } 
            else if (c == '"' && !inSingleQuotes) { inDoubleQuotes = !inDoubleQuotes; hasContent = true; } 
            else if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (currentToken.length() > 0 || hasContent) { tokens.add(currentToken.toString()); currentToken.setLength(0); hasContent = false; }
            } else { currentToken.append(c); }
        }
        if (currentToken.length() > 0 || hasContent) { tokens.add(currentToken.toString()); }
        return tokens;
    }

    private static String getExecutablePath(String command) {
        String pathVariable = System.getenv("PATH");
        if (pathVariable != null) {
            String[] directories = pathVariable.split(File.pathSeparator);
            for (String dir : directories) {
                File file = new File(dir, command);
                if (file.exists() && file.canExecute()) return file.getAbsolutePath();
            }
        }
        return null;
    }
}
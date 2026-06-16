import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {
    private static boolean lastKeyWasTab = false;

    public static void main(String[] args) throws Exception {
        // Turn terminal raw mode on so we capture tabs instantly
        setTerminalRawMode();

        Reader reader = new InputStreamReader(System.in);
        StringBuilder currentInputLine = new StringBuilder();
        String[] builtins = {"echo", "exit", "pwd", "cd", "type"};

        while (true) {
            // 1. Print the prompt ONCE at the start of a fresh line
            System.out.print("$ ");
            System.out.flush();

            currentInputLine.setLength(0); 
            lastKeyWasTab = false;

            // 2. Character-by-character polling loop
            while (true) {
                int ch = reader.read();
                if (ch == -1) break;

                char c = (char) ch;

                // Handle Backspace
                if (ch == 127 || ch == 8) {
                    lastKeyWasTab = false;
                    if (currentInputLine.length() > 0) {
                        currentInputLine.deleteCharAt(currentInputLine.length() - 1);
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                    continue;
                }

                // Handle Tab Key Autocompletion
                if (c == '\t') {
                    String partial = currentInputLine.toString();
                    
                    if (partial.isEmpty()) {
                        lastKeyWasTab = true;
                        continue;
                    }

                    // Gather matching builtins and executables
                    Set<String> matchesSet = new HashSet<>();
                    for (String b : builtins) {
                        if (b.startsWith(partial)) {
                            matchesSet.add(b);
                        }
                    }

                    String pathVariable = System.getenv("PATH");
                    if (pathVariable != null) {
                        String[] directories = pathVariable.split(File.pathSeparator);
                        for (String dir : directories) {
                            File folder = new File(dir);
                            if (folder.exists() && folder.isDirectory()) {
                                File[] files = folder.listFiles();
                                if (files != null) {
                                    for (File f : files) {
                                        if (f.getName().startsWith(partial) && f.canExecute()) {
                                            matchesSet.add(f.getName());
                                        }
                                    }
                                }
                            }
                        }
                    }

                    List<String> sortedMatches = new ArrayList<>(matchesSet);
                    Collections.sort(sortedMatches);

                    if (sortedMatches.isEmpty()) {
                        System.out.print("\u0007");
                        System.out.flush();
                        lastKeyWasTab = true;
                        continue;
                    }

                    // Case A: Single match -> complete fully with space
                    if (sortedMatches.size() == 1) {
                        currentInputLine.setLength(0);
                        currentInputLine.append(sortedMatches.get(0)).append(" ");
                        // Clear line visually and reprint current state cleanly
                        System.out.print("\r$ " + currentInputLine.toString());
                        System.out.flush();
                        lastKeyWasTab = false;
                        continue;
                    }

                    // Case B: Double Tab press -> show options
                    if (lastKeyWasTab) {
                        System.out.println();
                        System.out.println(String.join("  ", sortedMatches));
                        System.out.print("$ " + currentInputLine.toString());
                        System.out.flush();
                        lastKeyWasTab = false;
                        continue;
                    }

                    // Case C: First tab with multiple matches -> update to longest common prefix
                    String longestPrefix = findLongestCommonPrefix(sortedMatches);
                    if (longestPrefix.length() > partial.length()) {
                        currentInputLine.setLength(0);
                        currentInputLine.append(longestPrefix);
                        System.out.print("\r$ " + currentInputLine.toString());
                        System.out.flush();
                    } else {
                        System.out.print("\u0007");
                        System.out.flush();
                    }

                    lastKeyWasTab = true;
                    continue;
                }

                // Any other regular key press resets tab sequence
                lastKeyWasTab = false;

                // Handle Enter Key
                if (c == '\n' || c == '\r') {
                    System.out.println();
                    break; 
                }

                // Echo individual character to screen safely
                System.out.print(c);
                System.out.flush();
                currentInputLine.append(c);
            }

            // 3. Process parsed statement
            String trimmedInput = currentInputLine.toString().trim();
            if (trimmedInput.isEmpty()) {
                continue;
            }

            processCommand(trimmedInput);
        }
    }

    private static String findLongestCommonPrefix(List<String> strings) {
        if (strings == null || strings.isEmpty()) return "";
        String prefix = strings.get(0);
        for (int i = 1; i < strings.size(); i++) {
            while (strings.get(i).indexOf(prefix) != 0) {
                prefix = prefix.substring(0, prefix.length() - 1);
                if (prefix.isEmpty()) return "";
            }
        }
        return prefix;
    }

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

    private static void setTerminalRawMode() {
        try {
            String[] cmd = {"/bin/sh", "-c", "stty -icanon -echo min 1 < /dev/tty"};
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {}
    }

    private static void restoreTerminalCookedMode() {
        try {
            String[] cmd = {"/bin/sh", "-c", "stty sane < /dev/tty"};
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {}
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
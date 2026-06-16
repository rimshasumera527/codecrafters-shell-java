while (true) {
    // 1. Print the prompt exactly ONCE at the start of a fresh line
    System.out.print("$ ");
    System.out.flush();

    currentInputLine.setLength(0); // Clear buffer for new command
    lastKeyWasTab = false;

    // 2. Inner loop to capture individual characters for the current line
    while (true) {
        int ch = reader.read();
        if (ch == -1) break;

        char c = (char) ch;

        // Handle Backspace
        if (ch == 127 || ch == 8) {
            lastKeyWasTab = false;
            if (currentInputLine.length() > 0) {
                currentInputLine.deleteCharAt(currentInputLine.length() - 1);
                System.out.print("\b \b"); // Erase character visually
                System.out.flush();
            }
            continue;
        }

        // Handle Tab Key Autocompletion
        if (c == '\t') {
            String partial = currentInputLine.toString();
            // ... Your tab completion matching logic ...
            
            if (completed) {
                // To cleanly re-render after a autocompletion:
                // Clear the line visually and reprint the updated buffer
                System.out.print("\r$ " + currentInputLine.toString());
                System.out.flush();
            }
            continue;
        }

        // Handle Enter Key
        if (c == '\n' || c == '\r') {
            System.out.println(); // Push to a clean line
            break; // Break the character loop to process the command
        }

        // Echo exactly ONE character back to the screen as it is typed
        System.out.print(c);
        System.out.flush();
        currentInputLine.append(c);
    }

    // 3. Process the fully assembled command string
    String trimmedInput = currentInputLine.toString().trim();
    if (trimmedInput.isEmpty()) {
        continue;
    }
    
    processCommand(trimmedInput);
}
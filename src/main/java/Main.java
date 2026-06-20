import java.util.Scanner;
import java.io.File;
import java.util.List;
import java.util.ArrayList;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        String currentDirectory = System.getProperty("user.dir");

        while (true){
            System.out.print("$ ");
            String userInput = sc.nextLine();
            if (userInput.equals("exit")){
                break;
            }
            else if (containsPipe(userInput)) {
              List<List<String>> commands = splitOnPipe(parseArguments(userInput));
              runPipeline(commands, currentDirectory);
            }
            else if (userInput.startsWith("echo")) {
              List<String> tokens = parseArguments(userInput);

              int stdoutRedirect = findStdoutRedirect(tokens);
              int stderrRedirect = findStderrRedirect(tokens);
              if (stderrRedirect != -1) {
                String errorFile = tokens.get(stderrRedirect + 1);

                try (java.io.PrintWriter ignored = new java.io.PrintWriter(errorFile)) {
        
                }
            }
              int endIndex = tokens.size();

              if (stdoutRedirect != -1) {
                endIndex = stdoutRedirect;
              }

              if (stderrRedirect != -1) {
                endIndex = Math.min(endIndex, stderrRedirect);
              }

              String output = endIndex > 1 ? String.join(" ", tokens.subList(1, endIndex)) : "";
              if (stdoutRedirect == -1) {
                System.out.println(output);
              }
              else {
                String fileName = tokens.get(stdoutRedirect + 1);
                boolean append = isAppendRedirect(tokens.get(stdoutRedirect));

                try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(fileName, append))) {
                  writer.println(output);
                }
              }
            }
            else if (userInput.startsWith("type ")){
              String command = userInput.substring(5);
              if(command.equals("exit")||
                 command.equals("echo")||
                 command.equals("type")||
                 command.equals("pwd")||
                 command.equals("cd")){

                System.out.println(command + " is a shell builtin");
              
              }
              else{
                String path = System.getenv("PATH");
                String[] directories = path.split(":");
                
                boolean found = false;

                for(String dir : directories){
                  File file = new File(dir, command);

                  if(file.isFile() && file.canExecute()){
                    System.out.println(command + " is " + file.getAbsolutePath());
                    found = true;
                    break;
                  }
                  
                }
                if (!found){
                  System.out.println(command + ": not found");
                }
              }
            }
            else if (userInput.equals("pwd")){
              System.out.println(currentDirectory);
            }
            else if (userInput.startsWith("cd ")) {
              String targetDir = userInput.substring(3);

              File dir;
              
              if (targetDir.startsWith("~")){
                targetDir = System.getenv("HOME") + targetDir.substring(1);
              }

              if (targetDir.startsWith("/")) {
                dir = new File(targetDir).getCanonicalFile();
              } 
              else {
                dir = new File(currentDirectory, targetDir).getCanonicalFile();
              }

              if (dir.exists() && dir.isDirectory()) {
                currentDirectory = dir.getAbsolutePath();
              } 
              else {
                System.out.println("cd: " + targetDir + ": No such file or directory");
              }
            }            
            else{
              List<String> parts = parseArguments(userInput);

              List<List<String>> commands = splitOnPipe(parts);

              if (commands.size() > 1) {
                runPipeline(commands, currentDirectory);
              }
              else {
              String command = parts.get(0);

              String executablePath = findExecutable(command);

              if (executablePath != null){
                int stdoutRedirect = findStdoutRedirect(parts);
                int stderrRedirect = findStderrRedirect(parts);

                ProcessBuilder pb;

                if (stdoutRedirect != -1) {

                String outputFile = parts.get(stdoutRedirect + 1);
                boolean append = isAppendRedirect(parts.get(stdoutRedirect));

                List<String> commandParts = new ArrayList<>(parts.subList(0, stdoutRedirect));

                pb = new ProcessBuilder(commandParts);

                if (append) {
                  pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(outputFile)));
                } else {
                  pb.redirectOutput(new File(outputFile));
                }
                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                }
                else if (stderrRedirect != -1) {

                String errorFile = parts.get(stderrRedirect + 1);

                List<String> commandParts = new ArrayList<>(parts.subList(0, stderrRedirect));

                pb = new ProcessBuilder(commandParts);

               boolean append = parts.get(stderrRedirect).equals("2>>");

              if (append) {
                pb.redirectError(
                ProcessBuilder.Redirect.appendTo(new File(errorFile)));
              } 
              else {
                pb.redirectError(new File(errorFile));
              } 
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                }
                else {
                  pb = new ProcessBuilder(parts);
                  pb.inheritIO();
                }
                pb.directory(new File(currentDirectory));
                Process process = pb.start();
                process.waitFor();
              }
              else{
                System.out.println(command + ": command not found");
              }
              }
            }
        }
        sc.close();
    }

    private static String findExecutable(String command){
      String path = System.getenv("PATH");

      if (path == null){
        return null;
      }

      String[] directories = path.split(":");

      for(String dir : directories){
        File file = new File(dir, command);

        if (file.isFile() && file.canExecute()){
          return file.getAbsolutePath();
        }
      }
      return null;
    }
   private static List<String> parseArguments(String input) {
    List<String> tokens = new ArrayList<>();

    StringBuilder current = new StringBuilder();

    boolean inSingleQuote = false;
    boolean inDoubleQuote = false;
    boolean escaping = false;

    for (int i = 0; i < input.length(); i++) {
        char c = input.charAt(i);

        if (escaping) {
            current.append(c);
            escaping = false;
            continue;
        }

        if (!inSingleQuote && !inDoubleQuote && c == '\\') {
            escaping = true;
            continue;
        }

        if (inDoubleQuote && c == '\\') {
            if (i + 1 < input.length()) {
                char next = input.charAt(i + 1);

                if (next == '"' || next == '\\') {
                    current.append(next);
                    i++;
                    continue;
                }
            }

            current.append('\\');
            continue;
        }

        if (c == '\'' && !inDoubleQuote) {
            inSingleQuote = !inSingleQuote;
            continue;
        }

        if (c == '"' && !inSingleQuote) {
            inDoubleQuote = !inDoubleQuote;
            continue;
        }

        if (Character.isWhitespace(c)
                && !inSingleQuote
                && !inDoubleQuote) {

            if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }

            continue;
        }
        if (!inSingleQuote && !inDoubleQuote && c == '|') {
          if (current.length() > 0) {
            tokens.add(current.toString());
            current.setLength(0);
          }

          tokens.add("|");
          continue;
        }
        if (!inSingleQuote
        && !inDoubleQuote
        && c == '2'
        && i + 2 < input.length()
        && input.charAt(i + 1) == '>'
        && input.charAt(i + 2) == '>') {

    if (current.length() > 0) {
        tokens.add(current.toString());
        current.setLength(0);
    }

    tokens.add("2>>");
    i += 2;
    continue;
}
        if (!inSingleQuote && !inDoubleQuote && c == '2' && i + 1 < input.length() && input.charAt(i + 1) == '>') {
          if (current.length() > 0) {
            tokens.add(current.toString());
            current.setLength(0);
          }

          tokens.add("2>");
          i++;
          continue;
        }
        
        if (!inSingleQuote
                && !inDoubleQuote
                && c == '1'
                && i + 2 < input.length()
                && input.charAt(i + 1) == '>'
                && input.charAt(i + 2) == '>') {

            if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }

            tokens.add("1>>");
            i += 2;
            continue;
        }

        if (!inSingleQuote
                && !inDoubleQuote
                && c == '1'
                && i + 1 < input.length()
                && input.charAt(i + 1) == '>') {

            if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }

            tokens.add("1>");
            i++;
            continue;
        }

        if (!inSingleQuote
                && !inDoubleQuote
                && c == '>'
                && i + 1 < input.length()
                && input.charAt(i + 1) == '>') {

            if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }

            tokens.add(">>");
            i++;
            continue;
        }

        if (!inSingleQuote
                && !inDoubleQuote
                && c == '>') {

            if (current.length() > 0) {
                tokens.add(current.toString());
                current.setLength(0);
            }

            tokens.add(">");
            continue;
        }

        current.append(c);
    }

    if (current.length() > 0) {
        tokens.add(current.toString());
    }

    return tokens;
}  private static int findStdoutRedirect(List<String> parts) {
    for (int i = 0; i < parts.size(); i++) {
        String token = parts.get(i);

        if (token.equals(">") || token.equals("1>") || token.equals(">>") || token.equals("1>>")) {
            return i;
        }
    }
    return -1;
  }
  private static int findStderrRedirect(List<String> parts) {
    for (int i = 0; i < parts.size(); i++) {
        if (parts.get(i).equals("2>") || parts.get(i).equals("2>>")) {
            return i;
        }
    }
    return -1;
  }
  private static boolean isAppendRedirect(String token) {
    return token.equals(">>") || token.equals("1>>");
  }

  private static boolean containsPipe(String input) {
    return parseArguments(input).contains("|");
  }

  private static List<List<String>> splitOnPipe(List<String> tokens) {
    List<List<String>> commands = new ArrayList<>();
    List<String> current = new ArrayList<>();

    for (String token : tokens) {
      if (token.equals("|")) {
        commands.add(current);
        current = new ArrayList<>();
      } else {
        current.add(token);
      }
    }
    commands.add(current);

    return commands;
  }

  private static boolean isBuiltin(String command) {
    return command.equals("echo")
        || command.equals("type")
        || command.equals("pwd")
        || command.equals("cd");
  }

  // Runs a builtin as one stage of a pipeline, writing its output to `out`
  // instead of always going to System.out. Builtins don't read stdin in this
  // shell, so whatever was piped into this stage is simply discarded - this
  // matches real bash, where echo/pwd/type/cd never consume piped input either.
  private static void runBuiltinForPipeline(List<String> commandParts, String currentDirectory, java.io.PrintStream out) throws Exception {
    String command = commandParts.get(0);

    if (command.equals("echo")) {
      String output = commandParts.size() > 1
          ? String.join(" ", commandParts.subList(1, commandParts.size()))
          : "";
      out.println(output);
    }
    else if (command.equals("pwd")) {
      out.println(currentDirectory);
    }
    else if (command.equals("type")) {
      if (commandParts.size() < 2) {
        return;
      }
      String target = commandParts.get(1);

      if (target.equals("exit") || target.equals("echo") || target.equals("type")
          || target.equals("pwd") || target.equals("cd")) {
        out.println(target + " is a shell builtin");
      } else {
        String executablePath = findExecutable(target);
        if (executablePath != null) {
          out.println(target + " is " + executablePath);
        } else {
          out.println(target + ": not found");
        }
      }
    }
    else if (command.equals("cd")) {
      // Like real bash, a cd inside a pipeline runs in its own stage and
      // does not change the parent shell's working directory.
      if (commandParts.size() < 2) {
        return;
      }
      String targetDir = commandParts.get(1);

      if (targetDir.startsWith("~")) {
        targetDir = System.getenv("HOME") + targetDir.substring(1);
      }

      File dir;
      if (targetDir.startsWith("/")) {
        dir = new File(targetDir).getCanonicalFile();
      } else {
        dir = new File(currentDirectory, targetDir).getCanonicalFile();
      }

      if (!(dir.exists() && dir.isDirectory())) {
        out.println("cd: " + targetDir + ": No such file or directory");
      }
    }
  }

  // Runs a pipeline of 2 or more commands (dual-command, mixed with
  // builtins, or multi-command - all handled by the same general logic).
  // Each stage's output is fully buffered and fed as the next stage's
  // input; only the first stage's stdin is connected to the real terminal,
  // and only the last stage's stdout is connected to the real terminal.
  private static void runPipeline(List<List<String>> commands, String currentDirectory) throws Exception {
    byte[] inputForNext = null;

    for (int idx = 0; idx < commands.size(); idx++) {
      List<String> commandParts = commands.get(idx);
      boolean isLast = (idx == commands.size() - 1);
      String command = commandParts.get(0);

      java.io.ByteArrayOutputStream captured = isLast ? null : new java.io.ByteArrayOutputStream();

      if (isBuiltin(command)) {
        java.io.PrintStream out = isLast ? System.out : new java.io.PrintStream(captured);
        runBuiltinForPipeline(commandParts, currentDirectory, out);
      }
      else {
        if (findExecutable(command) == null) {
          System.out.println(command + ": command not found");
          return;
        }

        ProcessBuilder pb = new ProcessBuilder(commandParts);
        pb.directory(new File(currentDirectory));
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

        if (inputForNext == null) {
          pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
        }
        if (isLast) {
          pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        }

        Process process = pb.start();

        if (inputForNext != null) {
          byte[] inputBytes = inputForNext;
          Thread writer = new Thread(() -> {
            try {
              process.getOutputStream().write(inputBytes);
              process.getOutputStream().close();
            } catch (java.io.IOException e) {
              // Downstream process may have exited early; safe to ignore.
            }
          });
          writer.start();
        }

        if (!isLast) {
          captured.write(process.getInputStream().readAllBytes());
        }

        process.waitFor();
      }

      if (!isLast) {
        inputForNext = captured.toByteArray();
      }
    }
  }
}

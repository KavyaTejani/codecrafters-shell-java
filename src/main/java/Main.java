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
}

import java.util.Scanner;
import java.io.File;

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
            else if (userInput.startsWith("echo")){
                System.out.println(userInput.substring(5));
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
              
              if (targetDir.equals("~")){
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
              String[] parts = userInput.split(" ");
              String command = parts[0];

              String executablePath = findExecutable(command);

              if (executablePath != null){
                ProcessBuilder pb = new ProcessBuilder(parts);
                pb.directory(new File(currentDirectory));
                pb.inheritIO();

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
}

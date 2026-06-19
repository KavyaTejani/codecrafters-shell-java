import java.util.Scanner;
import java.io.File;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true){
            System.out.print("$ ");
            String userInput = sc.nextLine();
            if (userInput.equals("exit")){
                break;
            }
            else if (userInput.startsWith("echo")){
                System.out.println(userInput.substring(5));
            }
            else if (userInput.startsWith("type")){
              String command = userInput.substring(5);
              if(command.equals("exit")||command.equals("echo")||command.equals("type")){
                System.out.println(command + " is a shell builtin");
              }
              else{
                System.out.println(command + ": not found");
              }
            }
            else{
              String path = System.getenv("PATH");
              String[] directories = path.split(":");
              for(String dir : directories{
                File file = new File(dir, command);
                boolean found = false;

                if (file.isFile() && file.canExecute()){
                  System.out.pritnln(command + "is" + file.getAbsolutePath());
                  found = true;
                  break;
                }
              }
              if (!found){
                System.out.println(command + ": not found");
              }
            }
        }
        sc.close();
    }
};

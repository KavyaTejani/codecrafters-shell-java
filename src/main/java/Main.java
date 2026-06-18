import java.util.Scanner;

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
                if(userInput.equals("type exit") || 
                    userInput.equals("type echo") || 
                    userInput.equals("type type")){
                        System.out.println(userInput + " is a shell builtin");
                    }
                else{
                    System.out.println(userInput + ": not found");
                }
            }
            else{
            System.out.println(userInput + ": command not found");
            }
        }
        sc.close();
    }
}

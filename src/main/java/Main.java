import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true){
            System.out.print("$ ");
            String userInput = sc.nextLine();
            System.out.println(userInput + ": command not found");
            if (userInput.equals("exit")){
                break;
            }
        }
    }
}

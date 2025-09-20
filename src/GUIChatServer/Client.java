/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;
import java.io.*;
import java.net.*;
import java.util.Scanner;
/**
 *
 * @author quoct
 */
public class Client {

    public static String messageIn;
    public static String messageOut;
    public static Scanner keyboardInput;
    
    public static Socket client;
    
    public static ObjectOutputStream output;
    public static ObjectInputStream input;
    
    
    public static void main(String[] args) {
        try {
            client = new Socket(InetAddress.getByName("127.0.0.1"),12345);
            
            output = new ObjectOutputStream(client.getOutputStream());
            output.flush();
            input = new ObjectInputStream(client.getInputStream());
            
            
            //Send message to server
            System.out.println("Client says: ");
            keyboardInput = new Scanner(System.in);
            messageOut = keyboardInput.nextLine();
            output.writeObject(messageOut);
            output.flush();
            
            //Receive message from server
            System.out.println("Wait for response...");
            messageIn = (String) input.readObject();
            System.out.println("Server says: " + messageIn);
        } catch (Exception e) {
            
        }
    }
    
}

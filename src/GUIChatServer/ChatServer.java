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
public class ChatServer {

    public static String messageIn;
    public static String messageOut;
    public static Scanner keyboardInput;
    
    public static ServerSocket server;
    
    public static Socket connection;
    
    public static ObjectOutputStream output;
    public static ObjectInputStream input;
    
    
    public static void main(String[] args) {
        try {
            server = new ServerSocket(12345,100);
            System.out.println("Waiting for client to connect...");
            connection = server.accept();
            System.out.println("Client connected.");
            
            
            output = new ObjectOutputStream(connection.getOutputStream());
            output.flush();
            input = new ObjectInputStream(connection.getInputStream());
            
            //Receive message from client
            messageIn = (String)input.readObject();
            System.out.println("Clients says: " + messageIn);
            
            //Send message to client
            System.out.println("Response: ");
            keyboardInput = new Scanner(System.in);
            messageOut = keyboardInput.nextLine();
            output.writeObject(messageOut);
            output.flush();
            
        } catch (Exception e) {
            System.out.println("Oops! Server Error: " + e.toString());
        }
    }
    
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package GUIChatServer;
import java.io.*;
import javax.swing.*;
/**
 *
 * @author quoct
 */
public class ChatListener implements Runnable {
    private ObjectInputStream input;
    private JTextArea chatOutput;
    
    public ChatListener() {
        
    }

    public ChatListener(ObjectInputStream input, JTextArea chatOutput) {
        this.input = input;
        this.chatOutput = chatOutput;
    }
    
    public void run() {
        try {
            while(true) {
                //Read incoming message
                String messageIn = (String) (input.readObject());
                
                //Add the messages to ChatOutput text area
                chatOutput.append(messageIn +"\n");
            }
        } catch (Exception e) {
            System.out.println(e.toString());
        }
    }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;

import javax.swing.*;
import java.io.*;
import java.net.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.*;

/**
 *
 * @author quoct
 */
public class GUIClient extends JFrame {

    private JTextArea chatInput;
    private JTextArea chatOutput;

    private JButton send;

    private JPanel controlContainer;

    private ObjectOutputStream output;
    private ObjectInputStream input;
    private Socket connection;

    public GUIClient() {
        //set title bar
        super("Client");
        //set diemensions
        setSize(500, 500);

        BorderLayout layout = new BorderLayout();

        setLayout(layout);

        chatInput = new JTextArea(4, 30);
        chatOutput = new JTextArea(8, 30);

        send = new JButton("Send");

        controlContainer = new JPanel();

        controlContainer.add(chatInput);

        controlContainer.add(send);

        add(controlContainer, BorderLayout.SOUTH);
        add(chatOutput, BorderLayout.CENTER);

        //Add eventlistener to send button
        send.addActionListener(
                new ActionListener() {
            public void actionPerformed(ActionEvent ae) {
                sendData(chatInput);
            }
        }
        );
        
        
        //tell it to appear
        setVisible(true);

    }

    private void sendData(JTextArea out) {
        try {
            //Send message to server
            output.writeObject(out.getText());
            output.flush();
            
            //Clear input textbox after sending
            chatInput.setText("");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Oops: " + e.toString());
        }
    }

    public void connectToServer() {
        try {
            //Display pop-up to input server IP: 127.0.0.1
           String targetIP = JOptionPane.showInputDialog("Enter Server IP Address");
           
           //Declare socket
           connection = new Socket(InetAddress.getByName(targetIP),12345);
           
           //Input: response from server, Output: message to respond to the server
           output = new ObjectOutputStream(connection.getOutputStream());
           output.flush();
           input = new ObjectInputStream(connection.getInputStream());
           
           //Set threading pool as 1
           ExecutorService execute = Executors.newFixedThreadPool(1);
           
           //Passing response message to ChatListener for server to see
           ChatListener cl = new ChatListener(input,chatOutput);
           
           execute.execute(cl);
           
           
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Oops: " + e.toString());
        }

    }
    
    

    public static void main(String[] args) {
        GUIClient client = new GUIClient();
        
        client.connectToServer();
    }

}

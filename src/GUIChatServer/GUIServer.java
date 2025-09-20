/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;

import java.io.*;
import java.net.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 *
 * @author quoct
 */
public class GUIServer extends JFrame {

    private JTextArea chatInput;
    private JTextArea chatOutput;

    private JButton send;

    private JPanel controlContainer;

    private ObjectOutputStream output;
    private ObjectInputStream input;

    private ServerSocket server;

    private Socket connection;

    public GUIServer() {
        //set title bar
        super("Server");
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
            //Send message to client
            output.writeObject(out.getText());
            output.flush();
            
            //Clear input textbox after sending
            chatInput.setText("");
        } catch (Exception e) {
            System.out.println("Oops!: " + e.toString());
        }
    }

    public void connectToClient() {
        try {
            //Declare listening port on server
            server = new ServerSocket(12345, 100);
            System.out.println("Waiting for client...");
            
            //Accept incoming connection from client
            connection = server.accept();
            
            JOptionPane.showMessageDialog(null, "Client connected.");
            
            //Input: message from client, Output: send to client
            output = new ObjectOutputStream(connection.getOutputStream());
            output.flush();
            input = new ObjectInputStream(connection.getInputStream());

            //Set threading pool as 1
            ExecutorService execute = Executors.newFixedThreadPool(1);

            //Passing response message to ChatListener for client to see
            ChatListener cl = new ChatListener(input, chatOutput);
            
            execute.execute(cl);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Oops: " + e.toString());
        }

    }

    public static void main(String[] args) {
        GUIServer server = new GUIServer();

        server.connectToClient();
    }

}

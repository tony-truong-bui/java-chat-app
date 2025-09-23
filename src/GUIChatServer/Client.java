/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;
import java.io.*;
import java.net.*;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple console client used for testing the Message-based chat protocol.
 *
 * <p>This class connects to a server on localhost:12345, sends a single
 * {@link Message} (text), waits for a single {@link Message} response, then
 * prints the response details and exits.
 *
 * <p>Key points:
 * - Uses Java's ObjectOutputStream/ObjectInputStream to send/receive serialized
 *   {@code Message} objects. Both sides must share the same Message class.
 * - Demonstrates handling of both text and image messages: when a received
 *   Message contains image bytes, the client prints the byte length; otherwise
 *   it prints the textual content.
 * - Uses try-with-resources so sockets and streams are closed automatically.
 */
public class Client {

    // Last received/sent messages are kept as static fields for quick access in
    // a demo environment; not required for production code.
    public static Message messageIn;
    public static Message messageOut;

    private static final Logger LOGGER = Logger.getLogger(Client.class.getName());

    /**
     * Program entry point.
     *
     * <p>Flow:
     * 1. Open a TCP socket to 127.0.0.1:12345.
     * 2. Wrap the socket streams into Object streams for Message serialization.
     * 3. Read a line from the console and send it inside a Message.
     * 4. Block waiting for a Message response and display its contents.
     */
    public static void main(String[] args) {
        // Try-with-resources ensures all resources are closed automatically.
        try (Socket client = new Socket(InetAddress.getByName("127.0.0.1"), 12345);
             ObjectOutputStream output = new ObjectOutputStream(client.getOutputStream());
             ObjectInputStream input = new ObjectInputStream(client.getInputStream());
             BufferedReader console = new BufferedReader(new InputStreamReader(System.in)))  {

            // Prompt the user for a single-line message to send to the server
            System.out.print("Client says: ");
            String line = console.readLine();

            // If the user entered a non-empty line, send it wrapped in a Message
            if (line == null || line.trim().isEmpty()) {
                System.out.println("Please enter a valid message.");
            } else {
                // Create a Message with sender "Client" and the provided text
                Message messageOut = new Message("Client", line.trim());
                // Write the Message object to the ObjectOutputStream (serializes it)
                output.writeObject(messageOut);
                output.flush();

                // Wait for a response Message from the server
                System.out.println("Wait for response...");
                Object obj = input.readObject();

                // Validate the received object is a Message
                if (obj instanceof Message) {
                    Message messageIn = (Message) obj;

                    // If the message carries image bytes, we can't display the image
                    // here (console), so print the size instead. Otherwise print text.
                    if (messageIn.hasImage()) {
                        System.out.println("Server sent an image (" + (messageIn.getImageData() != null ? messageIn.getImageData().length + " bytes" : "null") + ")");
                    } else {
                        System.out.println("Server says: " + messageIn.getText());
                    }
                } else {
                    // Defensive: if we received something unexpected, show its type
                    System.out.println("Received unexpected object: " + (obj == null ? "null" : obj.getClass().getName()));
                }
            }
        } catch (IOException ioe) {
            // Network and I/O related errors (socket, streams, console read)
            LOGGER.log(Level.WARNING, "I/O error in client", ioe);
        } catch (ClassNotFoundException cnfe) {
            // Thrown by input.readObject() if the Message class is unknown
            LOGGER.log(Level.WARNING, "Unexpected object type received", cnfe);
        }
    }
    
}

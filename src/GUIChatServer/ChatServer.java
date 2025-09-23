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
 * Simple console-based chat server used for demonstrations and testing.
 *
 * <p>This class listens on TCP port 12345, accepts a single incoming client
 * connection, reads one {@link Message} object from the client, prints the
 * message details to the console (handles both text and image messages), then
 * allows the operator to type a single response which is sent back as a
 * {@link Message}.
 *
 * <p>Important notes:
 * - This is a blocking, single-connection server intended for simple testing
 *   and learning. It is not intended for production use.
 * - The server uses Java serialization (ObjectInputStream/ObjectOutputStream)
 *   to exchange {@code Message} objects. Both client and server must use the
 *   same {@code Message} class definition for compatibility.
 */
public class ChatServer {

    // Hold the last received message (kept for visibility/testing in this demo)
    public static Message messageIn;
    public static Scanner keyboardInput;

    // Logger for diagnostics and error reporting (better than printing stack traces)
    private static final Logger LOGGER = Logger.getLogger(ChatServer.class.getName());

    /**
     * Program entry point. Listens for one connection, receives one message,
     * and sends one response typed by the server operator.
     */
    public static void main(String[] args) {
        // Use try-with-resources for the ServerSocket so it will be closed
        // automatically when the try block exits.
        try (ServerSocket server = new ServerSocket(12345, 100)) {

            System.out.println("Waiting for client to connect...");

            // Accept a single client connection (blocking call). The accepted
            // Socket and the object streams are opened in another try-with-resources
            // so they will be closed automatically after use.
            try (Socket connection = server.accept();
                 ObjectOutputStream output = new ObjectOutputStream(connection.getOutputStream());
                 ObjectInputStream input = new ObjectInputStream(connection.getInputStream())){

                System.out.println("Client connected.");

                // --- Receive a Message from the client ---
                // Read an object from the ObjectInputStream. In this demo the
                // client is expected to send a Message instance.
                Object obj = input.readObject();
                if (obj instanceof Message) {
                    // Safe cast after instanceof check
                    messageIn = (Message) obj;

                    // If the Message carries image bytes, report the byte length.
                    // Otherwise print the text content.
                    if (messageIn.hasImage()) {
                        System.out.println("Client sent an image (" +
                                (messageIn.getImageData() != null ? messageIn.getImageData().length + " bytes" : "null") + ")");
                    } else {
                        System.out.println("Client sent text: " + messageIn.getText());
                    }

                } else {
                    // Received something other than a Message - log it for debugging
                    System.out.println("Received unexpected object: " + (obj == null ? "null" : obj.getClass().getName()));
                }

                // --- Send a response back to the client ---
                // Prompt the server operator for a line of text to send back.
                BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
                System.out.print("Response: ");

                // Note: keyboardInput (Scanner) is kept as a static field in case
                // other demo code expects it, but we use the BufferedReader here
                // to read the full response line.
                keyboardInput = new Scanner(System.in);
                String line = console.readLine();

                // If the operator typed a non-empty line, wrap it in a Message and send.
                if (line != null && !line.trim().isEmpty()) {
                    Message messageOut = new Message("Server", line.trim());
                    output.writeObject(messageOut);
                    output.flush();
                } else {
                    System.out.println("Please enter a valid response.");
                }

            } catch (Exception e) {
                // Log any exception that occurs during the per-client handling
                // (accept, read, or write). Using LOGGER makes it easier to
                // redirect/format logs in larger applications.
                LOGGER.log(Level.SEVERE, "Error during client communication", e);
            }

        } catch (Exception e) {
            // Log server-level errors (e.g. port already in use)
            LOGGER.log(Level.WARNING, "Server error", e);
        }
    }

}

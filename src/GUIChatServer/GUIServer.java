/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;

import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;


/**
 * GUIServer - a minimal Swing-based chat server UI.
 *
 * <p>What this class does
 * - Presents a small Swing window with two main areas:
 *   - `chatInput` (a writable {@link JTextPane}) where the server operator
 *     can type text and paste images (as inline icons).
 *   - `chatOutput` (a read-only {@link JTextPane}) that shows the chat history
 *     including text and embedded images.
 * - Listens on TCP port 12345 for a single client connection (see
 *   {@link #connectToClient()}). After accepting a connection it creates a
 *   background {@link ChatListener} to display incoming {@link Message}
 *   objects inside `chatOutput`.
 *
 * <p>Important implementation notes (read before editing behavior):
 * - Threading: GUI creation and updates must run on the Event Dispatch Thread
 *   (EDT). Blocking network calls (accept / readObject) must run off the EDT.
 *   This class creates the GUI on the EDT (in {@code main}) and runs the
 *   network accept on a background executor in {@link #connectToClient()}.
 * - Message protocol: the server and clients exchange serialized {@link Message}
 *   objects (either text messages or image payloads as byte[]). Both sides
 *   must have the same Message definition to interoperate.
 * - Document iteration: `sendData(...)` walks the input document by element
 *   runs and inspects each run's attributes to decide whether it contains an
 *   Icon (image) or plain text. It advances to each element's end offset so
 *   runs are not skipped.
 *
 * <p>Limitations / not intended usage
 * - This is an educational/demo implementation:
 *   - Only a single client is supported.
 *   - Streams/sockets are closed when the demo ends, but there is no full
 *     production error/retry logic.
 *   - No authentication or message framing beyond Java serialization.
 */
public class GUIServer extends JFrame {

    // Logger for reporting non-UI errors and warnings
    private static final Logger LOGGER = Logger.getLogger(GUIServer.class.getName());

    // UI components (final because we don't reassign them after construction)
    private final JTextPane chatInput;   // where the server operator types/pastes messages
    private final JTextPane chatOutput;  // displays chat history (text + images)

    private final JButton send;          // send button for sending chatInput's content

    private final JPanel controlContainer; // container holding chatInput and send button

    // Network streams & sockets
    private ObjectOutputStream output; // to send Message objects to client
    private ObjectInputStream input;   // to receive Message objects from client

    private ServerSocket server; // server socket used to accept a single client

    private Socket connection;   // accepted client socket

    /**
     * Build the UI and wire user actions.
     *
     * Notes for maintainers:
     * - We create the Swing components here (constructor). Keep heavy work out
     *   of the constructor and off the EDT — only UI initialization should be
     *   done here. Network operations happen in {@link #connectToClient()} on a
     *   background thread so the UI remains responsive.
     * - `chatInput` is a {@link JTextPane}, which supports inserting Images as
     *   icons. To allow Ctrl+V pasting of images you can set a
     *   {@link ClipboardImageTransferHandler} on it:
     *     chatInput.setTransferHandler(new ClipboardImageTransferHandler());
     */
    public GUIServer() {
        // Window title and size
        super("Server");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        BorderLayout layout = new BorderLayout();
        setLayout(layout);

        // Use JTextPane so we can embed images (icons) inline with text
        chatInput = new JTextPane();
        chatInput.setTransferHandler(new ClipboardImageTransferHandler());

        chatOutput = new JTextPane();
        chatOutput.setEditable(false); // output should be read-only

        //Create input scroll pane with preferred size
        JScrollPane inputScroll = new JScrollPane(chatInput);
        inputScroll.setPreferredSize(new Dimension(400, 100));

        // Place chatOutput into a scroll pane and add to the center region
        add(new JScrollPane(chatOutput), BorderLayout.CENTER);

        // Create controls
        send = new JButton("Send");
        controlContainer = new JPanel();

        // Add the input pane and send button into the control container
        controlContainer.add(inputScroll);
        controlContainer.add(send);

        // Place the control container at the bottom of the window
        add(controlContainer, BorderLayout.SOUTH);

        revalidate(); // Revalidate to ensure layout is updated
        repaint(); // Repaint to reflect any visual changes

        // When send is clicked: display locally and forward contents to the client
        send.addActionListener(this::onSend);

        // Show the window
        setVisible(true);
    }


    private void onSend(ActionEvent e) {
        Object src = e.getSource();
        // Display this server's own message on the right side

        displayYourOwnMessage(chatInput);
        // Extract text/icons from chatInput and send to client
        sendData(chatInput);
        // avoid unused variable warning for 'src'
        if (src == null) return;
    }
    /**
     * Append the server operator's message to the chat output and right-align it.
     *
     * Why we do this: it's a simple visual affordance to distinguish messages
     * the local user sent (right-aligned) from messages received from the
     * remote client (left-aligned). This method only mutates Swing models, so
     * it should be invoked on the EDT (it's called from an ActionListener,
     * which is already executed on the EDT).
     */
    private void displayYourOwnMessage(JTextPane inputPane) {
        // Get the StyledDocument backing the output area (chatOutput)
        StyledDocument outDoc = chatOutput.getStyledDocument();
        // Get the StyledDocument backing the input area passed in (inputPane)
        StyledDocument inDoc = inputPane.getStyledDocument();

        // Create an attribute set that represents right-alignment for paragraphs
        SimpleAttributeSet rightAlign = new SimpleAttributeSet();
        // Set the alignment constant to RIGHT on the attribute set
        StyleConstants.setAlignment(rightAlign, StyleConstants.ALIGN_RIGHT);

        // Apply the right-alignment paragraph attribute to the end of the
        // output document so the content we insert next will be right-aligned.
        // Note: use outDoc.getLength() (not an undefined variable) as the offset.
        outDoc.setParagraphAttributes(outDoc.getLength(), 1, rightAlign, false);

        try {
            // Start scanning the input document from the first position
            int pos = 0;
            // Loop until we've processed the entire input document
            while (pos < inDoc.getLength()) {
                // Get the Element (character run) that contains the offset 'pos'
                Element el = inDoc.getCharacterElement(pos);
                // Read the attribute set attached to that element (font, icon, etc.)
                AttributeSet as = el.getAttributes();
                // If the run has an Icon attribute (e.g. pasted image), retrieve it
                Icon icon = StyleConstants.getIcon(as);

                // Compute the element's start and end offsets in the document
                int start = el.getStartOffset();
                int end = el.getEndOffset();
                // Compute the length of this run (end is exclusive)
                int len = Math.max(0, end - start);

                if (icon != null) {
                    // If an icon exists on this run, prepare an AttributeSet that
                    // embeds the icon so inserting a placeholder string will render it
                    SimpleAttributeSet iconAttr = new SimpleAttributeSet();
                    StyleConstants.setIcon(iconAttr, ImageUtil.scaleIconToMaxWidth(icon, 300));
                    // Insert a short placeholder text; StyledDocument will render the icon
                    outDoc.insertString(outDoc.getLength(), "img", iconAttr);
                } else {
                    // No icon: extract the plain text for this run from the input
                    String text = inDoc.getText(start, len);
                    // Only insert non-empty text runs to avoid inserting whitespace-only runs
                    if (!text.isEmpty()) {
                        outDoc.insertString(outDoc.getLength(), text, null);
                    }
                }

                // Advance pos to the end of the current element so we process the next run
                pos = end;
            }

            // After copying all runs, append a newline to separate messages visually
            outDoc.insertString(outDoc.getLength(), "\n", null);
            // Move caret to the end so the newly-inserted content is visible (auto-scroll)
            chatOutput.setCaretPosition(outDoc.getLength());

        } catch (BadLocationException ble) {
            // If any insertion offsets were invalid, log a warning (should be rare)
            LOGGER.log(Level.WARNING, "Failed to display own message in chatOutput", ble);
        }
    }

    /**
     * Walk the styled document of the provided {@code chatInput} and send each
     * run as a {@link Message} to the connected client.
     *
     * Implementation details worth knowing:
     * - We iterate by character/element runs (using {@link StyledDocument#getCharacterElement})
     *   and advance to each element's end offset. This ensures we visit each run
     *   exactly once (avoids skipping or double-processing runs).
     * - For runs that have an {@link Icon} attribute we convert the icon to PNG
     *   bytes (see {@link #iconToPNGBytes(Icon)}) and send a Message that carries
     *   the image payload.
     * - For plain text runs we extract the text, trim it and send it as a text
     *   Message. Runs that are empty or whitespace-only are skipped.
     *
     * Preconditions & failure modes:
     * - This method assumes `output` is non-null (a client is connected). The
     *   method checks this and shows a dialog if no client is connected.
     * - Network I/O errors during writeObject will be logged. In production you
     *   should disable UI send controls while disconnected and implement retry
     *   and backoff strategies.
     */
    private void sendData(JTextPane chatInput) {
        if (output == null) {
            JOptionPane.showMessageDialog(this, "No client connected.");
            return;
        }
        try {
            StyledDocument doc = chatInput.getStyledDocument();

            int pos = 0;
            // Iterate document runs by advancing to each Element's end offset
            while (pos < doc.getLength()) {
                Element e = doc.getCharacterElement(pos);
                AttributeSet as = e.getAttributes();
                Icon icon = StyleConstants.getIcon(as);

                int start = e.getStartOffset();
                int end = e.getEndOffset();
                int len = Math.max(0, end - start);

                if (icon != null) {
                    // This run contains an inline image - convert and send
                    byte[] bytes = iconToPNGBytes(icon);
                    if (bytes != null) {
                        Message m = new Message("Server: ", bytes);
                        output.writeObject(m);
                        output.flush();
                    }
                } else {
                    try {
                        // Extract and send text for this run (skip empty runs)
                        String text = doc.getText(start, len);
                        if (!text.trim().isEmpty()) {
                            Message m = new Message("Server: ", text.trim());
                            output.writeObject(m);
                            output.flush();
                        }
                    } catch (BadLocationException ble) {
                        // Report but continue processing other runs
                        LOGGER.log(Level.WARNING, "Failed to extract text from chat input", ble);
                    }
                }
                pos = end; // Move to the next element run
            }

            // Clear the input after sending
            chatInput.setText("");
        } catch (IOException ioe) {
            // Report network/IO errors; in a real app handle reconnects and retries
            LOGGER.log(Level.WARNING, "Failed to send message to client", ioe);
            JOptionPane.showMessageDialog(this, "Error sending message: " + ioe.getMessage());
        }

    }

    /**
     * Convert an {@link Icon} (typically an {@link ImageIcon}) to PNG bytes.
     * This is used to serialize pasted images and send them over the socket.
     *
     * Implementation notes:
     * - We render the Icon into a {@link BufferedImage} then encode it with
     *   {@link ImageIO#write(BufferedImage, String, OutputStream)} which yields
     *   platform-independent PNG bytes.
     * - The caller should consider limiting the maximum image size before
     *   sending to avoid very large payloads.
     *
     * @param icon the icon to convert
     * @return PNG-encoded bytes or null if conversion fails
     */
    private byte[] iconToPNGBytes(Icon icon) {
        if (!(icon instanceof ImageIcon)) {
            LOGGER.log(Level.WARNING, "Icon is not an ImageIcon, cannot convert.");
            return null;
        }
        int w = Math.max(1, icon.getIconWidth());
        int h = Math.max(1, icon.getIconHeight());

        BufferedImage bi = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = bi.createGraphics();
        icon.paintIcon(null, g, 0, 0);
        g.dispose();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(bi, "png", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to convert icon to PNG bytes", e);
            return null;
        }
    }

    /**
     * Listen for a client connection, initialize object streams, and start the
     * {@link ChatListener} which will display incoming messages.
     *
     * Threading notes:
     * - This method performs blocking network I/O (ServerSocket.accept()) and
     *   should therefore be executed on a background thread (the program's
     *   {@code main} schedules it on an executor so the UI's EDT is not blocked).
     */
    public void connectToClient() {
        try {
            // Declare listening port on server
            server = new ServerSocket(12345, 100);
            LOGGER.info("Waiting for client...");

            // Accept an incoming connection (blocks until a client connects)
            connection = server.accept();

            // Notify the operator on the EDT that a client connected
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Client connected."));

            // Create object streams for sending/receiving Message objects
            output = new ObjectOutputStream(connection.getOutputStream());
            output.flush();
            input = new ObjectInputStream(connection.getInputStream());

            // Create and run the listener that receives messages from the client
            ChatListener cl = new ChatListener(input, chatOutput);
            new Thread(cl, "ChatListener-thread").start();

        } catch (Exception e) {
            // Show error on the EDT and log it
            LOGGER.log(Level.WARNING, "Failed in connectToClient", e);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Oops: " + e.getMessage()));
        }

    }

    /**
     * Program entry — create the GUI on the EDT and run the network accept
     * asynchronously so the UI remains responsive.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GUIServer server = new GUIServer();
            Executors.newSingleThreadExecutor().execute(server::connectToClient);
        });
    }

}

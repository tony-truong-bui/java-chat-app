/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package GUIChatServer;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple GUI chat client.
 *
 * <p>Overview
 * - Provides a small Swing window with an editable input area (`chatInput`) and
 *   a read-only output area (`chatOutput`). The input area accepts pasted
 *   images (as icons) and plain text. Messages are sent as serialized {@link Message}
 *   objects via an {@link ObjectOutputStream}.
 *
 * <p>Threading model (important)
 * - Swing components must be created and modified on the Event Dispatch Thread
 *   (EDT). The UI is constructed on the EDT in {@code main} below. Long-running
 *   or blocking operations (socket connect, accept, readObject) must NOT run
 *   on the EDT because they will freeze the UI. Therefore {@link #connectToServer}
 *   performs blocking network I/O and should be invoked from a background
 *   thread (see the {@code main} implementation which dispatches it off the EDT).
 *
 * <p>Message handling
 * - sendData inspects the input pane's {@link StyledDocument} by element runs
 *   (character-level elements). For each run it checks whether the run has an
 *   Icon attribute (an image pasted into the document) or plain text. Icons are
 *   converted to PNG byte[] (via {@link #iconToPNGBytes}) and sent in a
 *   Message; text runs are trimmed and sent as text Messages.
 *
 * <p>Usage notes and limitations
 * - This is a demo client: it supports a single server connection and basic
 *   text/image messaging. For production use, add connection status, retries,
 *   authentication, and resource cleanup.
 */
public class GUIClient extends JFrame {

    private static final Logger LOGGER = Logger.getLogger(GUIClient.class.getName());

    // Input area where the user types text and can paste images (as icons)
    private final JTextPane chatInput;
    // Output area where chat history is displayed (supports styled text & icons)
    private final JTextPane chatOutput;

    private final JButton send;

    // Container for input and send button (placed at BorderLayout.SOUTH)
    private final JPanel controlContainer;

    // Network streams & socket. These are initialized after connectToServer().
    private ObjectOutputStream output;
    private ObjectInputStream input;
    private Socket connection;

    public GUIClient() {
        // Build UI on the EDT (constructor is invoked from the EDT in main)
        super("Client");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Exit application on close

        BorderLayout layout = new BorderLayout();
        setLayout(layout);

        // Use JTextPane so we can embed icons (images) inline with text
        chatInput = new JTextPane();
        // Allow pasting images into the input pane. The transfer handler inserts
        // an ImageIcon into the document when an image is pasted from clipboard.
        chatInput.setTransferHandler(new ClipboardImageTransferHandler());

        chatOutput = new JTextPane();
        chatOutput.setEditable(false); // output is read-only

        // Put the output inside a scroll pane so history can scroll
        add(new JScrollPane(chatOutput), BorderLayout.CENTER);

        //Create scroll pane for input area
        JScrollPane inputScroll = new JScrollPane(chatInput);
        inputScroll.setPreferredSize(new Dimension(400, 100));

        send = new JButton("Send");

        controlContainer = new JPanel();

        // Wrap input in a small scroll pane so pasted images or multi-line text
        // have a reasonable visible area.
        controlContainer.add(inputScroll);
        controlContainer.add(send);

        add(controlContainer, BorderLayout.SOUTH);

        revalidate(); // Revalidate to ensure layout is updated
        repaint(); // Repaint to reflect any visual changes

        // The Send button: first show the message locally (right-aligned), then
        // pack up the document contents and send to the server in one pass.
        send.addActionListener(this::onSend);

        setVisible(true);
    }

    /**
     * Action handler for the Send button. Uses the ActionEvent parameter so
     * static analysis tools won't flag the parameter as unused.
     */
    private void onSend(ActionEvent e) {
        // optional lightweight usage of the event (no side-effects)
        Object src = e.getSource();
        // Display and send
        displayYourOwnMessage(chatInput);
        sendData(chatInput);
        // avoid unused variable warning for 'src'
        if (src == null) return;
    }

    /**
     * Append the user's own text into the chat output and right-align it.
     *
     * Notes:
     * - This method mutates Swing models and therefore must be called on the
     *   EDT. The Send button's ActionListener already runs on the EDT.
     */
    private void displayYourOwnMessage(JTextPane inputPane) {
        StyledDocument outDoc = chatOutput.getStyledDocument();
        StyledDocument inDoc = inputPane.getStyledDocument();
        SimpleAttributeSet rightAlign = new SimpleAttributeSet();
        StyleConstants.setAlignment(rightAlign, StyleConstants.ALIGN_RIGHT);

        // Set paragraph attributes for the next inserted text to be right-aligned
        outDoc.setParagraphAttributes(outDoc.getLength(), 1, rightAlign, false);

        try {
            int pos = 0;
            while (pos < inDoc.getLength()) {
                Element el = inDoc.getCharacterElement(pos);
                AttributeSet as = el.getAttributes();
                Icon icon = StyleConstants.getIcon(as);

                int start = el.getStartOffset();
                int end = el.getEndOffset();
                int len = Math.max(0, end - start);
                if(icon != null) {
                    SimpleAttributeSet iconAttr = new SimpleAttributeSet();
                    StyleConstants.setIcon(iconAttr, ImageUtil.scaleIconToMaxWidth(icon, 300));
                    outDoc.insertString(outDoc.getLength(), "img", iconAttr);
                } else {
                    String text = inDoc.getText(start, len);
                    if (text.isEmpty()) {
                        outDoc.insertString(outDoc.getLength(), text, null);
                    }
                }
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
     * Inspect the {@code chatInput} document and send its contents as Message objects.
     *
     * Implementation details (important to understand):
     * - We iterate by character "runs" (StyledDocument.getCharacterElement).
     *   Each run groups characters with the same attributes (e.g. text style or
     *   an Icon). This lets us detect inline icons that represent pasted images.
     * - For runs with an Icon attribute, we convert the Icon to PNG bytes and
     *   send it as an image Message. For text runs we send the trimmed text.
     * - We advance by each element's end offset (pos = end) to avoid skipping
     *   runs — don't mix a for-loop with i++ and an additional i += len; use
     *   element boundaries instead.
     *
     * Preconditions and user feedback:
     * - If not connected (output == null) we show an error dialog and return.
     * - This method performs network I/O (writeObject) but does not block the
     *   EDT because it is called from the EDT only after connectToServer has
     *   established output; however large images may still cause short pauses.
     */
    private void sendData(JTextPane chatInput) {
        if (output == null) {
            JOptionPane.showMessageDialog(this, "Please enter your message", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            StyledDocument doc = chatInput.getStyledDocument();

            // Walk document by element runs to preserve attributes (icons vs text)
            int pos = 0;
            while (pos < doc.getLength()) {
                Element e = doc.getCharacterElement(pos);
                AttributeSet as = e.getAttributes();
                Icon icon = StyleConstants.getIcon(as);

                int start = e.getStartOffset();
                int end = e.getEndOffset(); // exclusive
                int len = Math.max(0, end - start);

                if (icon != null) {
                    // Convert icon to PNG byte array and send as an image message
                    byte[] bytes = iconToPNGBytes(icon);
                    if (bytes != null) {
                        Message m = new Message("Client: ", bytes);
                        output.writeObject(m);
                        output.flush();
                    }
                } else {
                    try {
                        // Extract the text for this run. Runs may contain a special
                        // placeholder character for icons; trim and skip empty runs.
                        String text = doc.getText(start, len);
                        if (!text.trim().isEmpty()) {
                            Message m = new Message("Client: ", text.trim());
                            output.writeObject(m);
                            output.flush();
                        }
                    } catch (BadLocationException ex) {
                        LOGGER.log(Level.WARNING, "Bad location reading document text", ex);
                    }
                }

                // Advance to the next run. Using end offset ensures we don't skip or
                // double-process elements (this replaces the buggy i++ + i += len pattern).
                pos = end;
            }

            // Clear input textbox after sending
            chatInput.setText("");

        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to send data to server", e);
            JOptionPane.showMessageDialog(null, "Oops: " + e.getMessage());
        }
    }

    /**
     * Helper to convert an Icon (ImageIcon) to PNG bytes.
     *
     * Details:
     * - We render the Icon into a BufferedImage and encode it as PNG using
     *   ImageIO. This gives portable bytes that can be sent over the network.
     * - For large images you may want to scale or compress before sending to
     *   reduce memory and network usage.
     */
    private byte[] iconToPNGBytes(Icon icon) {
        if (!(icon instanceof ImageIcon)) return null;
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
     * Establish a connection to the chat server and start the background listener.
     *
     * Notes on blocking behavior:
     * - This method performs blocking network calls (Socket connect, ObjectInputStream
     *   creation). It should therefore be executed on a background thread so the
     *   UI's EDT remains responsive. The {@code main} below schedules this call
     *   on a background executor.
     */
    public void connectToServer() {
        try {
            //Display pop-up to input server IP: 127.0.0.1
            String targetIP = JOptionPane.showInputDialog("Enter Server IP Address (127.0.0.1 for local):");
            if (targetIP == null || targetIP.trim().isEmpty()) return; // user cancelled

            // Establish socket connection (blocking)
            connection = new Socket(InetAddress.getByName(targetIP), 12345);

            // Wrap streams for object serialization
            output = new ObjectOutputStream(connection.getOutputStream());
            output.flush();
            input = new ObjectInputStream(connection.getInputStream());

            // Start the ChatListener on a background thread so it can block on readObject()
            ChatListener cl = new ChatListener(input, chatOutput);
            new Thread(cl, "ChatListener-thread").start();

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to connect to server", e);
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Oops: " + e.getMessage()));
        }

    }

    /**
     * Program entry: construct GUI on the EDT and invoke connect on a background thread.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GUIClient client = new GUIClient();
            // Run blocking connect on a background thread to avoid freezing the UI
            Executors.newSingleThreadExecutor().execute(client::connectToServer);
        });
    }

}

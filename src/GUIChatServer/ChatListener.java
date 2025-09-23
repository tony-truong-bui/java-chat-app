/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package GUIChatServer;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import javax.imageio.ImageIO;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Background listener that reads {@link Message} objects from an
 * {@link ObjectInputStream} and updates a {@link JTextPane} (chatOutput)
 * with received text or inline images.
 *
 * <p>Responsibilities:
 * - Read objects from the provided ObjectInputStream in a loop.
 * - Validate that the received object is a Message and skip unexpected types.
 * - Decode image bytes to a BufferedImage when the Message carries an image.
 * - Insert text or image content into the chat output. All Swing UI updates
 *   are scheduled on the Event Dispatch Thread (EDT) via
 *   {@link SwingUtilities#invokeLater(Runnable)}.
 *
 * <p>Design notes:
 * - Long-running or blocking I/O (readObject) runs on this background thread,
 *   so we must not update Swing components directly from this thread. That is
 *   why updates are wrapped in invokeLater.
 * - Image decoding uses ImageIO.read(ByteArrayInputStream) which returns a
 *   BufferedImage or null if decoding fails; failures are handled gracefully
 *   by inserting a small text notification instead of crashing.
 */
public class ChatListener implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(ChatListener.class.getName());

    // Input stream to read Message objects from the remote peer
    private ObjectInputStream input;
    // JTextPane used to display received messages (text and images)
    private JTextPane chatOutput;

    // Default constructor (kept for frameworks/tools that may require it)
    public ChatListener() {

    }

    /**
     * Construct a ChatListener bound to the provided input stream and output pane.
     *
     * @param input      ObjectInputStream to read Message objects from
     * @param chatOutput JTextPane where messages will be displayed
     */
    public ChatListener(ObjectInputStream input, JTextPane chatOutput) {
        this.input = input;
        this.chatOutput = chatOutput;
    }

    /**
     * Main loop: read objects, validate Message type, and dispatch UI updates.
     *
     * This method runs on a background thread. It performs blocking I/O and
     * schedules any UI updates on the EDT using {@link SwingUtilities#invokeLater}.
     */
    @Override
    public void run() {
        try {
            while (true) {
                Object obj;
                try {
                    // Blocking read from the stream; this may throw EOFException
                    // when the remote peer closes the connection.
                    obj = input.readObject();
                } catch (EOFException eof) {
                    // Remote closed the stream; exit cleanly
                    LOGGER.log(Level.INFO, "Input stream closed by peer");
                    break;
                }

                // If the incoming object is not a Message, log and skip it. This
                // prevents ClassCastException and keeps the listener robust to
                // unexpected traffic.
                if (!(obj instanceof Message)) {
                    LOGGER.log(Level.WARNING, "Received unexpected object of type: {0}", obj == null ? "null" : obj.getClass().getName());
                    continue; // Skip non-Message objects
                }

                // Safe cast: obj is a Message
                final Message msg = (Message) obj;

                // All Swing component updates must run on the Event Dispatch Thread.
                // We use invokeLater to schedule the document updates without
                // blocking this I/O thread.
                SwingUtilities.invokeLater(() -> {

                    StyledDocument sd = chatOutput.getStyledDocument();

                    try {
                        // If the Message carries image bytes, attempt to decode them
                        if (msg.hasImage() && msg.getImageData() != null) {
                            BufferedImage img = null;
                            try (ByteArrayInputStream bais = new ByteArrayInputStream(msg.getImageData())) {
                                // ImageIO.read returns null if the data cannot be decoded
                                img = ImageIO.read(bais);
                            } catch (IOException ioe) {
                                // Decoding failed; log and fall through to the fallback below
                                LOGGER.log(Level.WARNING, "Error decoding image bytes", ioe);
                            }

                            if (img != null) {
                                // Optionally scale down large images to a reasonable width
                                final int MAX_WIDTH = 300;
                                Image displayImage = img;
                                if (img.getWidth() > MAX_WIDTH) {
                                    int newH = (int) ((double) img.getHeight() * ((double) MAX_WIDTH / img.getWidth()));
                                    displayImage = img.getScaledInstance(MAX_WIDTH, newH, Image.SCALE_SMOOTH);
                                }
                                ImageIcon icon = new ImageIcon(displayImage);

                                // Prepare paragraph alignment (left for incoming messages)
                                SimpleAttributeSet para = new SimpleAttributeSet();
                                StyleConstants.setAlignment(para, StyleConstants.ALIGN_LEFT);
                                sd.setParagraphAttributes(sd.getLength(), 1, para, false);

                                // Create an attribute set that carries the icon and insert it
                                SimpleAttributeSet iconAttr = new SimpleAttributeSet();
                                StyleConstants.setIcon(iconAttr, ImageUtil.scaleIconToMaxWidth(icon, 300));

                                // Insert a small placeholder string rendered as the icon,
                                // then add a newline for separation.
                                sd.insertString(sd.getLength(), "img", iconAttr);
                                sd.insertString(sd.getLength(), "\n", null);

                            } else {
                                // Image decoding failed: insert a text notification instead
                                sd.insertString(sd.getLength(),
                                        (msg.getSender() != null ? msg.getSender() + ": " : "") +
                                                "[image received but could not be decoded]\n", null);
                            }

                        } else {
                            // Plain text message: left-align and append to the document
                            SimpleAttributeSet leftAlign = new SimpleAttributeSet();
                            StyleConstants.setAlignment(leftAlign, StyleConstants.ALIGN_LEFT);
                            sd.setParagraphAttributes(sd.getLength(), 1, leftAlign, false);

                            String textLine = (msg.getSender() != null ? msg.getSender() + ": " : "") +
                                    (msg.getText() != null ? msg.getText() : "[null message]");
                            sd.insertString(sd.getLength(), textLine + "\n", leftAlign);
                        }

                        // Keep the view scrolled to the bottom after inserting new content
                        chatOutput.setCaretPosition(sd.getLength());

                    } catch (BadLocationException ble) {
                        // This should not happen for valid insertion offsets, but log it
                        LOGGER.log(Level.WARNING, "BadLocationException while updating chatOutput", ble);
                    }

                }); // end invokeLater
            }
        } catch (ClassNotFoundException cnfe) {
            LOGGER.log(Level.SEVERE, "Class not found while reading from stream", cnfe);
        } catch (IOException ioe) {
            LOGGER.log(Level.INFO, "I/O error in ChatListener (stream likely closed)", ioe);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error in ChatListener", ex);
        } finally {
            // Listener loop ended; log that we're stopping. Do not close the
            // stream here if other code is responsible for connection lifecycle.
            LOGGER.log(Level.INFO, "ChatListener stopping");
        }
    }
}

package GUIChatServer;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * TransferHandler that allows pasting images and plain text into a JTextPane.
 *
 * <p>Usage: call {@code myTextPane.setTransferHandler(new ClipboardImageTransferHandler());}
 * Then users can paste (Ctrl+V) images from the clipboard (if the clipboard provides
 * DataFlavor.imageFlavor) or plain text (DataFlavor.stringFlavor). Pasted images are
 * inserted as an {@link ImageIcon} into the document (via {@link JTextPane#insertIcon}).
 *
 * <p>Notes & limitations:
 * - This handler only checks for imageFlavor and stringFlavor. Other clipboard types
 *   (file lists, HTML, rich text) are ignored.
 * - The handler inserts the image/icon as-is. If you need to scale or convert the image
 *   for sending over the network, do that at the time you extract the document contents
 *   (for example, convert ImageIcon to bytes).
 * - This code runs on the Event Dispatch Thread (EDT) because paste actions happen on the UI
 *   thread; UI updates (insertIcon / replaceSelection) are therefore safe.
 */
public class ClipboardImageTransferHandler extends TransferHandler {

    // Logger for non-UI error reporting (better than printStackTrace)
    private static final Logger LOGGER = Logger.getLogger(ClipboardImageTransferHandler.class.getName());

    /**
     * Determine whether the incoming transferable contains a flavor we support.
     * We support imageFlavor (Image objects) and stringFlavor (plain text).
     *
     * @param comp the component receiving the drop/paste (ignored except for type-checking)
     * @param flavors array of available data flavors
     * @return true if any supported DataFlavor is present, false otherwise
     */
    @Override
    public boolean canImport(JComponent comp, DataFlavor[] flavors) {
        // iterate available flavors and see if any matches supported types
        for (DataFlavor flavor : flavors) {
            if (DataFlavor.imageFlavor.equals(flavor) || DataFlavor.stringFlavor.equals(flavor)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Import data from the Transferable into the component.
     * If the Transferable provides an Image, insert it as an ImageIcon.
     * If it provides a String, insert the text at the current caret/selection.
     *
     * @param comp the destination component (we expect a JTextPane)
     * @param t the Transferable that holds clipboard data
     * @return true if the data was handled and inserted, false otherwise
     */
    @Override
    public boolean importData(JComponent comp, Transferable t) {
        // Only handle JTextPane instances (the implementation uses insertIcon/replaceSelection)
        if (!(comp instanceof JTextPane)) {
            return false;
        }
        JTextPane textPane = (JTextPane) comp;
        try {
            // Prefer images: if clipboard contains image data, extract and insert it
            if (t.isDataFlavorSupported(DataFlavor.imageFlavor)) {
                // The clipboard may expose imageFlavor as an Image object (java.awt.Image)
                Image img = (Image) t.getTransferData(DataFlavor.imageFlavor);
                if (img != null) {
                    // Wrap image in an ImageIcon and insert into the JTextPane document
                    ImageIcon icon = new ImageIcon(img);
                    textPane.insertIcon(icon);
                    return true;
                }
            // If it's not an image, but contains plain text, insert the string
            } else if (t.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                String text = (String) t.getTransferData(DataFlavor.stringFlavor);
                // replaceSelection will insert the text at the caret or replace the selected text
                textPane.replaceSelection(text);
                return true;
            }
        } catch (UnsupportedFlavorException | IOException ex) {
            // Log at WARNING level with the exception; UI thread should not print stack traces
            LOGGER.log(Level.WARNING, "Failed to import clipboard data", ex);
        }
        return false;
    }
}

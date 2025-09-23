package GUIChatServer;

import java.io.Serializable;

/* Simple serializable message wrapper.
   - if hasImage is true, imageData contains PNG bytes.
   - otherwise text contains the message text.
*/

public class Message implements Serializable {
    private static final long serialVersionUID = 1L;
    public final String sender;
    public final String text;
    public final boolean hasImage;  // true if imageData is valid
    public final byte[] imageData;  // PNG bytes if hasImage is true


    public Message(String sender, String text) {
        this.sender = sender;
        this.text = text;
        this.hasImage = false;
        this.imageData = null;
    }

    public Message(String sender, byte[] imageData) {
        this.sender = sender;
        this.text = null;
        this.hasImage = true;
        this.imageData = imageData;
    }

    /**
     * Return whether this message carries an image payload.
     */
    public boolean hasImage() {
        return this.hasImage;
    }

    // Optional convenience getters (fields are public so these are not required,
    // but they improve readability in some callers).
    public String getSender() {
        return sender;
    }

    public String getText() {
        return text;
    }

    public byte[] getImageData() {
        return imageData;
    }
}

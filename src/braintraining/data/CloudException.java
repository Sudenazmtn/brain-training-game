package braintraining.data;

/** Online veritabanıyla ilgili bir hata. Mesajı kullanıcıya gösterilebilir. */
public class CloudException extends Exception {

    public CloudException(String message) {
        super(message);
    }

    public CloudException(String message, Throwable cause) {
        super(message, cause);
    }
}

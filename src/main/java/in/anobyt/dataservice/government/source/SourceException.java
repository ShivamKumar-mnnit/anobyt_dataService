package in.anobyt.dataservice.government.source;

/** A source could not be read. The message is shown to administrators. */
public class SourceException extends RuntimeException {

    public SourceException(String message) {
        super(message);
    }
}

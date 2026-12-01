package aar.websocket.domain;

// The catalogue could not be read (REST service down, wrong token, unexpected answer...)
public final class CatalogUnavailableException extends RuntimeException {

    public CatalogUnavailableException(String message) {
        super(message);
    }

    public CatalogUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}

package aar.websocket.application;

// A request from a user that the rules do not allow (unknown zone, parking of another zone...).
// The message is meant for that user; the other users are not affected.
public final class OperationNotAllowedException extends RuntimeException {

    public OperationNotAllowedException(String message) {
        super(message);
    }
}

package org.milk13.joint.client.core;

/**
 * The reason a connection ended or could not be opened.
 *
 * @param problem what happened, for the user interface to translate
 * @param detail  technical detail in English, for example {@code "WebSocket status 1006"} or
 *                the message of a network error
 */
public record Disconnect(ConnectionProblem problem, String detail) {

    /** An English sentence for logs and plain output, for example "Connection lost (WebSocket status 1006)". */
    public String describe() {
        String text;
        switch (problem) {
            case CLOSED: text = "Connection closed"; break;
            case SERVER_STOPPED: text = "The server is shutting down"; break;
            case CONNECTION_LOST: text = "Connection lost"; break;
            case NO_ANSWER: text = "No answer from the server"; break;
            case REJECTED: text = "Rejected by the server"; break;
            case SERVER_ERROR: text = "Server error"; break;
            default: text = "Cannot reach the server"; break;
        }
        return detail == null || detail.isEmpty() ? text : text + " (" + detail + ")";
    }

    /** Maps a WebSocket close status code (RFC 6455, section 7.4.1) to a problem. */
    static Disconnect ofCloseStatus(int statusCode, String reason) {
        ConnectionProblem problem;
        switch (statusCode) {
            case 1000: problem = ConnectionProblem.CLOSED; break;
            case 1001: problem = ConnectionProblem.SERVER_STOPPED; break;
            case 1006: problem = ConnectionProblem.CONNECTION_LOST; break;
            case 1008: problem = ConnectionProblem.REJECTED; break;
            case 1011: problem = ConnectionProblem.SERVER_ERROR; break;
            default: problem = ConnectionProblem.CLOSED; break;
        }
        return new Disconnect(problem, "WebSocket status " + statusCode
                + (reason == null || reason.isEmpty() ? "" : ": " + reason));
    }
}

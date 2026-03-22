package com.studentportal.exception;

public class PortalAuthException extends RuntimeException {
    public PortalAuthException(String message) { super(message); }
    public PortalAuthException(String message, Throwable cause) { super(message, cause); }
}

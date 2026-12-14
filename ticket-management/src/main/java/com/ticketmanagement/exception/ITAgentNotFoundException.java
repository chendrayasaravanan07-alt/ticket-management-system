package com.ticketmanagement.exception;

public class ITAgentNotFoundException extends RuntimeException {

    public ITAgentNotFoundException(String message) {
        super(message);
    }
}
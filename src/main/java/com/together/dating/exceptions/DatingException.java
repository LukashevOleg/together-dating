package com.together.dating.exceptions;

public class DatingException {

    public static class DateEventNotFoundException extends RuntimeException {
        public DateEventNotFoundException(Long id) {
            super("DateEvent not found: " + id);
        }
    }

    public static class AccessDeniedException extends RuntimeException {
        public AccessDeniedException() {
            super("You don't have access to this invitation");
        }
    }

    public static class InvalidStatusTransitionException extends RuntimeException {
        public InvalidStatusTransitionException(String from, String to) {
            super("Cannot transition from " + from + " to " + to);
        }
    }

    public static class SelfInviteException extends RuntimeException {
        public SelfInviteException() {
            super("You cannot invite yourself");
        }
    }
}
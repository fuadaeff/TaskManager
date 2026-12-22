package org.example.taskmanager.exception;

import org.example.taskmanager.domain.TaskStatus;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(TaskStatus from, TaskStatus to) {
        super("Cannot change task status from " + from + " to " + to
                + ". Allowed: " + from.allowedTransitions());
    }
}

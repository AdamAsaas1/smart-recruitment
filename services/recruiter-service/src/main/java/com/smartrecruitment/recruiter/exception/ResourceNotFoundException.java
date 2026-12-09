package com.smartrecruitment.recruiter.exception;

/** Ressource introuvable : renvoyee en HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

package kh.edu.istad.iam.domain.exception;

import kh.edu.istad.common.domain.exception.DomainException;

public class ForbiddenDomainException extends DomainException {
    public ForbiddenDomainException(String message) {
        super(message);
    }
}

package com.liviubiur.socialservice.domain.exception;

public class FraudUserException extends RuntimeException {

    public FraudUserException(String likerId) {
        super(String.format(
                "User %s is flagged as fraudulent and cannot perform this action.", likerId
        ));
    }

}

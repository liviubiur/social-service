package com.liviubiur.socialservice.domain.port.in;

public interface FraudDetectionInputPort {

    void evaluateFraud(String userId);

}

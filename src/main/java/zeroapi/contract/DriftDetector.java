package zeroapi.contract;

import zeroapi.http.HttpResponseData;
import zeroapi.model.*;
import java.util.*;

/**
 * Detects response changes against a contract, reporting errors rather than
 * throwing.
 */
public class DriftDetector {
    public List<ValidationError> detect(HttpResponseData response, ContractConfig contract) {
        if (contract == null)
            return List.of();
        List<ValidationError> e = new ContractValidator().validateResponse(response, contract);
        if (!e.isEmpty())
            return e;
        return List.of();
    }

    public List<ValidationError> detectDrift(HttpResponseData response, ContractConfig contract) {
        return detect(response, contract);
    }

    public static List<ValidationError> compare(Object expected, Object actual) {
        if (Objects.equals(expected, actual))
            return List.of();
        return List
                .of(new ValidationError("response.body", "Response differs from contract", "drift", expected, actual));
    }
}

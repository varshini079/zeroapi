package zeroapi.contract;

import zeroapi.http.HttpResponseData;
import zeroapi.json.JsonNode;
import zeroapi.model.*;
import java.util.*;

/**
 * Detects response changes against a contract, reporting errors rather than
 * throwing.
 */
public class DriftDetector {
    public List<ValidationError> detect(HttpResponseData response, ContractConfig contract) {
        if (contract == null || response == null)
            return List.of();

        List<ValidationError> errors = new ContractValidator().validateResponse(response, contract);
        if (!errors.isEmpty())
            return errors;

        Object expected = contract.getExpectedBody();
        if (expected == null)
            return List.of();

        JsonNode expectedNode = JsonNode.fromValue(expected);
        JsonNode actualNode = response.jsonNode();
        if (actualNode == null)
            return List.of(new ValidationError("response.body", "Response body is not valid JSON", "drift",
                    expected, response.getBody()));

        if (expectedNode instanceof JsonNode.ObjectNode expectedObject && actualNode instanceof JsonNode.ObjectNode) {
            for (Map.Entry<String, JsonNode> entry : expectedObject.asObject().entrySet()) {
                String field = entry.getKey();
                JsonNode expectedField = entry.getValue();
                JsonNode actualField = actualNode.get(field);
                if (actualField == null)
                    return List.of(new ValidationError("response.body." + field, "Missing response field", "drift",
                            expectedField.toJava(), null));
                if (!Objects.equals(expectedField.toJava(), actualField.toJava()))
                    return List.of(new ValidationError("response.body." + field, "Response differs from contract",
                            "drift", expectedField.toJava(), actualField.toJava()));
            }
        }
        return List.of();
    }

    public List<ValidationError> detectDrift(HttpResponseData response, ContractConfig contract) {
        return detect(response, contract);
    }

    public static List<ValidationError> compare(Object expected, Object actual) {
        if (Objects.equals(expected, actual))
            return List.of();
        return List.of(new ValidationError("response.body", "Response differs from contract", "drift", expected, actual));
    }
}

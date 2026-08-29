package zeroapi.model;

import java.util.*;

public class ContractConfig {
    private Set<Integer> expectedStatuses = new LinkedHashSet<>();
    private Map<String, Object> requestSchema, responseSchema;
    private Map<String, String> requiredRequestHeaders = new LinkedHashMap<>(),
            expectedResponseHeaders = new LinkedHashMap<>();
    private Object expectedBody;
    private boolean strictSchema = true;

    public Set<Integer> getExpectedStatuses() {
        return expectedStatuses;
    }

    public void setExpectedStatuses(Collection<Integer> s) {
        expectedStatuses = new LinkedHashSet<>(s);
    }

    public void setExpectedStatus(int status) {
        expectedStatuses.clear();
        expectedStatuses.add(status);
    }

    public Map<String, Object> getRequestSchema() {
        return requestSchema;
    }

    public void setRequestSchema(Map<String, Object> s) {
        requestSchema = s;
    }

    public Map<String, Object> getResponseSchema() {
        return responseSchema;
    }

    public void setResponseSchema(Map<String, Object> s) {
        responseSchema = s;
    }

    public Map<String, String> getRequiredRequestHeaders() {
        return requiredRequestHeaders;
    }

    public Map<String, String> getExpectedResponseHeaders() {
        return expectedResponseHeaders;
    }

    public Object getExpectedBody() {
        return expectedBody;
    }

    public void setExpectedBody(Object x) {
        expectedBody = x;
    }

    public boolean isStrictSchema() {
        return strictSchema;
    }

    public void setStrictSchema(boolean x) {
        strictSchema = x;
    }
}

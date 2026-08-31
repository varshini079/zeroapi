package zeroapi.model;

import java.util.*;

public class ApiTest {
    private String name;
    private String requestId;
    private ApiRequest request;
    private TimeoutConfig timeout;
    private ContractConfig contract = new ContractConfig();
    private Map<String, Object> assertions = new LinkedHashMap<>();

    public ApiTest() {
    }

    public ApiTest(String n, ApiRequest r) {
        name = n;
        request = r;
    }

    public String getName() {
        return name;
    }

    public void setName(String n) {
        name = n;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String id) {
        requestId = id == null || id.isBlank() ? null : id.trim();
    }

    public ApiRequest getRequest() {
        return request;
    }

    public void setRequest(ApiRequest r) {
        request = r;
    }

    public TimeoutConfig getTimeout() {
        return timeout;
    }

    public void setTimeout(TimeoutConfig v) {
        timeout = v;
    }

    public void setTimeout(String raw) {
        if (raw == null || raw.isBlank()) {
            timeout = null;
            return;
        }
        timeout = TimeoutConfig.fromRaw(raw, "test");
    }

    public ContractConfig getContract() {
        return contract;
    }

    public void setContract(ContractConfig c) {
        contract = c == null ? new ContractConfig() : c;
    }

    public Map<String, Object> getAssertions() {
        return assertions;
    }

    public void setAssertions(Map<String, Object> a) {
        assertions = a == null ? new LinkedHashMap<>() : a;
    }
}

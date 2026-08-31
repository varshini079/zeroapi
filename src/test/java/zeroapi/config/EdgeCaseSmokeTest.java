package zeroapi.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import zeroapi.model.ApiRequest;
import zeroapi.model.ApiTest;
import zeroapi.model.ContractConfig;

public final class EdgeCaseSmokeTest {
    private EdgeCaseSmokeTest() {
    }

    public static void main(String[] args) {
        testZeroAndCurlDetection();
        testRequestNormalization();
        testFromMapParsing();
        System.out.println("Edge case checks passed");
    }

    private static void testZeroAndCurlDetection() {
        assert !TestFileLoader.looksLikeZero("plain text") : "Plain text should not be treated as a zero file";
        assert TestFileLoader.looksLikeZero("REQUEST:\nGET https://example.com") : "Zero requests should be recognized";

        assert !TestFileLoader.looksLikeCurl("GET https://example.com") : "HTTP requests should not be treated as curl";
        assert TestFileLoader.looksLikeCurl("curl -X GET https://example.com") : "Curl commands should be recognized";
    }

    private static void testRequestNormalization() {
        ApiRequest request = new ApiRequest();
        request.setMethod("post");
        request.header("X-Test", "1");
        request.query("user", "42");
        request.path("id", "7");

        assert "POST".equals(request.getMethod()) : "Method should be upper-cased";
        assert "1".equals(request.getHeaders().get("X-Test")) : "Header should be stored";
        assert "42".equals(request.getQueryParams().get("user")) : "Query param should be stored";
        assert "7".equals(request.getPathParams().get("id")) : "Path param should be stored";
    }

    private static void testFromMapParsing() {
        Map<String, Object> requestMap = new LinkedHashMap<>();
        requestMap.put("method", "GET");
        requestMap.put("url", "https://example.com/items");
        requestMap.put("headers", Map.of("Authorization", "Bearer abc"));

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", "edge-case");
        map.put("request", requestMap);
        map.put("response", Map.of("expectedStatus", 204, "expectedBody", Map.of("ok", true)));

        ApiTest test = TestFileLoader.fromMap(map);
        assert "edge-case".equals(test.getName()) : "Name should be preserved";
        assert "GET".equals(test.getRequest().getMethod()) : "Request method should be parsed";
        assert test.getContract().getExpectedStatuses().contains(204) : "Expected status should be kept";

        Map<String, Object> blankIdMap = new LinkedHashMap<>();
        blankIdMap.put("requestId", "   ");
        blankIdMap.put("request", Map.of("url", "https://example.com/blank"));
        ApiTest blankIdTest = TestFileLoader.fromMap(blankIdMap);
        assert blankIdTest.getRequestId() == null : "Blank request IDs should be ignored";

        ContractConfig contract = new ContractConfig();
        contract.setExpectedStatus(201);
        assert Set.of(201).equals(contract.getExpectedStatuses()) : "Single expected status should be stored";
    }
}

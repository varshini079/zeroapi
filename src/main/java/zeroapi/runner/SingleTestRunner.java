package zeroapi.runner;

import zeroapi.contract.*;
import zeroapi.environment.*;
import zeroapi.http.*;
import zeroapi.model.*;
import java.util.*;

public class SingleTestRunner {
    private final HttpClientService http;
    private final ContractValidator validator;

    public SingleTestRunner() {
        this(new HttpClientService());
    }

    public SingleTestRunner(HttpClientService h) {
        http = h;
        validator = new ContractValidator();
    }

    public RunResult run(ApiTest test, VariableResolver env) throws Exception {
        List<ValidationError> pre = validator.validateRequest(test.getRequest(), test.getContract());
        if (!pre.isEmpty())
            return new RunResult(test, null, pre);
        HttpResponseData response = http.send(test.getRequest(), env);
        return new RunResult(test, response, validator.validateResponse(response, test.getContract()));
    }

    public RunResult run(ApiTest test, Map<String, String> env) throws Exception {
        return run(test, new VariableResolver(env, false));
    }

    public static class RunResult {
        private final ApiTest test;
        private final HttpResponseData response;
        private final List<ValidationError> errors;

        public RunResult(ApiTest t, HttpResponseData r, List<ValidationError> e) {
            test = t;
            response = r;
            errors = e;
        }

        public ApiTest getTest() {
            return test;
        }

        public HttpResponseData getResponse() {
            return response;
        }

        public List<ValidationError> getErrors() {
            return errors;
        }

        public boolean isPassed() {
            return errors.isEmpty();
        }
    }
}

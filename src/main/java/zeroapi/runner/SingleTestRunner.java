package zeroapi.runner;

import zeroapi.contract.*;
import zeroapi.environment.*;
import zeroapi.http.*;
import zeroapi.model.*;
import java.util.*;
import java.util.concurrent.TimeoutException;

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
        return run(test, env, null);
    }

    public RunResult run(ApiTest test, VariableResolver env, TimeoutConfig cliTimeout) throws Exception {
        List<ValidationError> pre = new ArrayList<>();
        pre.addAll(validator.validateRequest(test.getRequest(), test.getContract()));
        pre.addAll(zeroapi.config.SchemaRegistry.validateRequestBodySchema(test));
        if (!pre.isEmpty())
            return new RunResult(test, null, pre, RunResult.ResultStatus.FAIL);
        TimeoutConfig effectiveTimeout = TimeoutConfig.resolveEffective(
                cliTimeout,
                test.getRequest() == null ? null : test.getRequest().getTimeout(),
                test.getTimeout());
        try {
            HttpResponseData response = http.send(test.getRequest(), env, effectiveTimeout);
            List<ValidationError> responseErrors = validator.validateResponse(response, test.getContract());
            return new RunResult(test, response, responseErrors, RunResult.ResultStatus.fromErrors(responseErrors));
        } catch (TimeoutException e) {
            return new RunResult(test, null,
                    List.of(new ValidationError("request", e.getMessage() == null ? "TIMEOUT: Request exceeded the configured timeout." : e.getMessage(), "timeout", null, null)),
                    RunResult.ResultStatus.TIMEOUT);
        }
    }

    public RunResult run(ApiTest test, Map<String, String> env) throws Exception {
        return run(test, new VariableResolver(env, false), null);
    }

    public static class RunResult {
        public enum ResultStatus {
            PASS,
            FAIL,
            TIMEOUT;

            public static ResultStatus fromErrors(List<ValidationError> errors) {
                if (errors == null || errors.isEmpty()) {
                    return PASS;
                }
                return FAIL;
            }
        }

        private final ApiTest test;
        private final HttpResponseData response;
        private final List<ValidationError> errors;
        private final ResultStatus status;

        public RunResult(ApiTest t, HttpResponseData r, List<ValidationError> e) {
            this(t, r, e, ResultStatus.fromErrors(e));
        }

        public RunResult(ApiTest t, HttpResponseData r, List<ValidationError> e, ResultStatus s) {
            test = t;
            response = r;
            errors = e == null ? List.of() : e;
            status = s == null ? ResultStatus.fromErrors(errors) : s;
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

        public ResultStatus getStatus() {
            return status;
        }

        public boolean isPassed() {
            return status == ResultStatus.PASS;
        }

        public boolean isTimeout() {
            return status == ResultStatus.TIMEOUT;
        }
    }
}

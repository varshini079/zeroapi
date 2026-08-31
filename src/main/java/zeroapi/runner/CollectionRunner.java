package zeroapi.runner;

import zeroapi.environment.VariableResolver;
import zeroapi.model.ApiTest;
import zeroapi.model.TimeoutConfig;
import java.util.*;

public class CollectionRunner {
    private final SingleTestRunner runner;

    public CollectionRunner() {
        runner = new SingleTestRunner();
    }

    public CollectionRunner(SingleTestRunner r) {
        runner = r;
    }

    public List<SingleTestRunner.RunResult> run(List<ApiTest> tests, VariableResolver env) throws Exception {
        return run(tests, env, null, false);
    }

    public List<SingleTestRunner.RunResult> run(List<ApiTest> tests, Map<String, String> env) throws Exception {
        return run(tests, new VariableResolver(env, false), null, false);
    }

    public List<SingleTestRunner.RunResult> run(List<ApiTest> tests, VariableResolver env, TimeoutConfig cliTimeout, boolean failFast) throws Exception {
        List<SingleTestRunner.RunResult> out = new ArrayList<>();
        for (ApiTest t : tests) {
            try {
                SingleTestRunner.RunResult result = runner.run(t, env, cliTimeout);
                out.add(result);
                if (failFast && !result.isPassed()) {
                    break;
                }
            } catch (Exception ex) {
                SingleTestRunner.RunResult result = new SingleTestRunner.RunResult(t, null,
                        List.of(new zeroapi.model.ValidationError("request",
                                ex.getMessage() == null ? ex.toString() : ex.getMessage(), "transport", null, null)),
                        SingleTestRunner.RunResult.ResultStatus.FAIL);
                out.add(result);
                if (failFast) {
                    break;
                }
            }
        }
        return out;
    }
}

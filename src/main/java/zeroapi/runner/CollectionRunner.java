package zeroapi.runner;

import zeroapi.environment.VariableResolver;
import zeroapi.model.ApiTest;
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
        List<SingleTestRunner.RunResult> o = new ArrayList<>();
        for (ApiTest t : tests) {
            try {
                o.add(runner.run(t, env));
            } catch (Exception ex) {
                o.add(new SingleTestRunner.RunResult(t, null, List.of(new zeroapi.model.ValidationError("request",
                        ex.getMessage() == null ? ex.toString() : ex.getMessage(), "transport", null, null))));
            }
        }
        return o;
    }

    public List<SingleTestRunner.RunResult> run(List<ApiTest> tests, Map<String, String> env) throws Exception {
        return run(tests, new VariableResolver(env, false));
    }
}

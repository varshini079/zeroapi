package zeroapi.report;

import zeroapi.runner.SingleTestRunner;
import java.util.*;

public class ReportGenerator {
    private final ConsoleReporter console = new ConsoleReporter();

    public void print(Collection<SingleTestRunner.RunResult> r) {
        console.report(r);
    }

    public String generate(Collection<SingleTestRunner.RunResult> r) {
        return ConsoleReporter.format(r);
    }
}

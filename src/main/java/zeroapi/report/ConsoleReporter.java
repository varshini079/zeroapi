package zeroapi.report;

import zeroapi.runner.SingleTestRunner;
import java.io.*;
import java.util.*;

public class ConsoleReporter {
    public void report(SingleTestRunner.RunResult r) {
        String n = r.getTest().getName();
        if (r.isPassed()) {
            var x = r.getResponse();
            System.out.printf("PASS %s (%d, %d ms)%n", n, x == null ? 0 : x.getStatusCode(),
                    x == null ? 0 : x.getDurationMs());
        } else {
            System.out.println("FAIL " + n);
            for (var e : r.getErrors())
                System.out.println("  - " + e);
        }
    }

    public void report(Collection<SingleTestRunner.RunResult> rs) {
        int pass = 0;
        for (var r : rs) {
            report(r);
            if (r.isPassed())
                pass++;
        }
        System.out.printf("%n%d passed, %d failed%n", pass, rs.size() - pass);
    }

    public static String format(Collection<SingleTestRunner.RunResult> rs) {
        StringWriter w = new StringWriter();
        int p = 0;
        for (var r : rs) {
            if (r.isPassed())
                p++;
            w.append(r.isPassed() ? "PASS " : "FAIL ").append(r.getTest().getName()).append('\n');
        }
        w.append(p + " passed, " + (rs.size() - p) + " failed");
        return w.toString();
    }
}

package zeroapi.report;

import zeroapi.runner.SingleTestRunner;
import java.io.StringWriter;
import java.util.Collection;

public class ConsoleReporter {

    public void report(SingleTestRunner.RunResult r) {
        String name = r.getTest().getName();
        var response = r.getResponse();

        if (r.isPassed()) {
            System.out.printf(
                    "PASS %s (%d, %d ms)%n",
                    name,
                    response == null ? 0 : response.getStatusCode(),
                    response == null ? 0 : response.getDurationMs()
            );
            return;
        }

        System.out.printf("FAIL %s (%d, %d ms)%n",
                name,
                response == null ? 0 : response.getStatusCode(),
                response == null ? 0 : response.getDurationMs());

        if (response != null && response.getBody() != null && !response.getBody().isBlank()) {
            String body = response.getBody().replace("\r", "").replace("\n", " ");
            if (body.length() > 300)
                body = body.substring(0, 297) + "...";
            System.out.println("Response body: " + body);
        }

        for (Object error : r.getErrors()) {
            System.out.println();
            System.out.println(error);
        }

        System.out.println();
    }

    public void report(Collection<SingleTestRunner.RunResult> results) {
        int passed = 0;

        for (SingleTestRunner.RunResult result : results) {
            report(result);

            if (result.isPassed()) {
                passed++;
            }
        }

        System.out.printf(
                "%n%d passed, %d failed%n",
                passed,
                results.size() - passed
        );
    }

    public static String format(Collection<SingleTestRunner.RunResult> results) {
        StringWriter writer = new StringWriter();
        int passed = 0;

        for (SingleTestRunner.RunResult result : results) {

            if (result.isPassed()) {
                passed++;

                writer.append("PASS ")
                        .append(result.getTest().getName())
                        .append('\n');

            } else {
                writer.append("CONTRACT FAILED\n");

                for (Object error : result.getErrors()) {
                    writer.append(String.valueOf(error))
                            .append("\n\n");
                }
            }
        }

        writer.append(String.format(
                "%d passed, %d failed",
                passed,
                results.size() - passed
        ));

        return writer.toString();
    }
}
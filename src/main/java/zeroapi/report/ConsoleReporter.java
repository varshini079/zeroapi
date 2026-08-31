package zeroapi.report;

import zeroapi.model.ApiRequest;
import zeroapi.model.ValidationError;
import zeroapi.runner.SingleTestRunner;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ConsoleReporter {

    public void report(SingleTestRunner.RunResult result) {
        System.out.println(formatSingleResult(result, false, false));
    }

    public void report(Collection<SingleTestRunner.RunResult> results) {
        report(results, false, false);
    }

    public void report(Collection<SingleTestRunner.RunResult> results, boolean quiet, boolean verbose) {
        if (quiet) {
            printQuietSummary(results);
            return;
        }

        List<SingleTestRunner.RunResult> items = new ArrayList<>(results);
        for (int i = 0; i < items.size(); i++) {
            SingleTestRunner.RunResult result = items.get(i);
            System.out.println(formatSingleResult(result, false, verbose));
            if (i < items.size() - 1) {
                System.out.println();
            }
        }
        System.out.println(buildCollectionSummary(items));
    }

    public static String formatSingleResult(SingleTestRunner.RunResult result, boolean quiet, boolean verbose) {
        if (result == null) {
            return "No result available.";
        }

        if (quiet) {
            var request = result.getTest() == null ? null : result.getTest().getRequest();
            var response = result.getResponse();
            String methodAndPath = ResponseFormatter.describeRequest(request);
            String status = response == null ? "ERR" : ResponseFormatter.formatStatus(response.getStatusCode());
            String time = response == null ? "n/a" : ResponseFormatter.formatDuration(response.getDurationMs());
            String symbol = result.isPassed() ? "✓" : "✗";
            return symbol + " " + methodAndPath + " " + String.format("%1$-6s %2$s", status, time);
        }

        StringBuilder out = new StringBuilder();
        ApiRequest request = result.getTest() == null ? null : result.getTest().getRequest();
        var response = result.getResponse();

        out.append("ZeroAPI\n");
        out.append("══════════════════════════════════════════════════════════════\n\n");

        if (request != null) {
            out.append(ResponseFormatter.describeRequest(request)).append("\n");
        } else {
            out.append(result.getTest() == null ? "Request" : result.getTest().getName()).append("\n");
        }
        out.append("──────────────────────────────────────────────────────────────\n\n");

        if (verbose && request != null) {
            out.append("Request\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            out.append("Method: ").append(request.getMethod()).append("\n");
            out.append("URL: ").append(request.getUrl()).append("\n");
            if (request.getBody() != null) {
                out.append("\nBody\n");
                out.append(ResponseFormatter.formatBody(String.valueOf(request.getBody())));
            }
            out.append("\n");
        }

        if (result.isTimeout()) {
            out.append("Status:       TIMEOUT\n");
            out.append("Time taken:   unavailable\n");
            out.append("Response:     client stopped waiting\n");
            out.append("Size:         unavailable\n\n");
            out.append("Timeout\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            for (ValidationError error : result.getErrors()) {
                out.append(error.getMessage()).append("\n");
            }
            out.append("\nResult: TIMEOUT");
            return out.toString();
        }

        if (response != null) {
            out.append("Status:       ").append(ResponseFormatter.formatStatus(response.getStatusCode())).append("\n");
            out.append("Time taken:   ").append(ResponseFormatter.formatDuration(response.getDurationMs())).append("\n");
            out.append("Response:     ").append(ResponseFormatter.formatDuration(response.getDurationMs())).append("\n");
            out.append("Size:         ").append(ResponseFormatter.formatSize(response.getBody() == null ? 0 : response.getBody().getBytes(java.nio.charset.StandardCharsets.UTF_8).length)).append("\n");

            out.append("\nResponse Body\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            out.append(ResponseFormatter.formatBody(response.getBody()));
        } else {
            out.append("Status:       unavailable\n");
            out.append("Time taken:   unavailable\n");
            out.append("Response:     unavailable\n");
            out.append("Size:         unavailable\n\n");
            out.append("Response Body\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            out.append("<empty>\n");
        }

        if (!result.getErrors().isEmpty()) {
            out.append("\nContract Validation\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            out.append("✗ Schema validation failed\n\n");
            for (ValidationError error : result.getErrors()) {
                String pretty = ResponseFormatter.formatValidationError(error);
                out.append(pretty).append("\n");
            }
        } else {
            out.append("\nContract Validation\n");
            out.append("──────────────────────────────────────────────────────────────\n");
            out.append("✓ Schema validation passed\n");
        }

        out.append("\nResult: ").append(result.isPassed() ? "PASS" : "FAIL");
        return out.toString();
    }

    static void printQuietSummary(Collection<SingleTestRunner.RunResult> results) {
        int passed = 0;
        for (SingleTestRunner.RunResult result : results) {
            System.out.println(formatSingleResult(result, true, false));
            if (result.isPassed()) {
                passed++;
            }
        }
        System.out.printf("%n%d passed, %d failed%n", passed, results.size() - passed);
    }

    static String buildCollectionSummary(Collection<SingleTestRunner.RunResult> results) {
        long total = results.size();
        long passed = results.stream().filter(SingleTestRunner.RunResult::isPassed).count();
        long failed = total - passed;
        long duration = results.stream()
                .map(SingleTestRunner.RunResult::getResponse)
                .filter(java.util.Objects::nonNull)
                .mapToLong(r -> r.getDurationMs())
                .sum();

        StringBuilder out = new StringBuilder();
        out.append("\n══════════════════════════════════════════════════════════════\n");
        out.append("Summary\n\n");
        out.append("Total:    ").append(total).append("\n");
        out.append("Passed:   ").append(passed).append("\n");
        out.append("Failed:   ").append(failed).append("\n");
        out.append("Time taken: ").append(ResponseFormatter.formatDuration(duration)).append("\n\n");
        out.append("Result: ").append(failed == 0 ? "PASS" : "FAIL");
        return out.toString();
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
                writer.append("FAIL ")
                        .append(result.getTest().getName())
                        .append('\n');
                for (Object error : result.getErrors()) {
                    writer.append(String.valueOf(error)).append("\n\n");
                }
            }
        }

        writer.append(String.format("%d passed, %d failed", passed, results.size() - passed));
        return writer.toString();
    }
}

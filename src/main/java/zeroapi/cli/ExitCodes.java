package zeroapi.cli;

public final class ExitCodes {
    public static final int SUCCESS = 0;
    public static final int TEST_OR_REQUEST_FAILURE = 1;
    public static final int CONTRACT_VALIDATION_FAILURE = 2;
    public static final int CLI_USAGE_ERROR = 3;
    public static final int CONFIGURATION_OR_PARSER_ERROR = 4;

    private ExitCodes() {
    }
}

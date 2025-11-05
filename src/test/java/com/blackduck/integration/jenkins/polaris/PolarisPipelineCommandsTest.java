package com.blackduck.integration.jenkins.polaris;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.blackduck.integration.jenkins.exception.JenkinsUserFriendlyException;
import com.blackduck.integration.jenkins.extensions.JenkinsIntLogger;
import com.blackduck.integration.jenkins.polaris.extensions.pipeline.PipelineCreateChangeSetFile;
import com.blackduck.integration.polaris.common.exception.PolarisIntegrationException;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PolarisPipelineCommandsTest {

    private static final String POLARIS_CLI_NAME = "polarisCliName";
    private static final String POLARIS_ARGUMENTS = "polarisArguments";
    private static final String CHANGE_SET_FILE_PATH = "path/to/changeSetFile.txt";
    private static final int STATUS_CODE_SKIP = -1;
    private static final int STATUS_CODE_SUCCESS = 0;
    private static final int STATUS_CODE_FAILURE = 1;
    private static final int NO_ISSUES = 0;
    private static final int SOME_ISSUES = 1;
    private static final int JOB_TIMEOUT_IN_MINUTES = 1;
    private static final String INCLUSION_PATTERNS = "FILES_TO_INCLUDE";
    private static final String EXCLUSION_PATTERNS = "FILES_TO_EXCLUDE";

    private JenkinsIntLogger logger;
    private PolarisCliRunner mockedCliRunner;
    private PolarisIssueChecker mockedIssueChecker;
    private ChangeSetFileCreator mockedChangeSetFileCreator;
    private PipelineCreateChangeSetFile createChangeSetFile;

    @BeforeEach
    void beforeEach() {
        logger = JenkinsIntLogger.logToStandardOut();
        mockedCliRunner = mock(PolarisCliRunner.class);
        mockedIssueChecker = mock(PolarisIssueChecker.class);
        mockedChangeSetFileCreator = mock(ChangeSetFileCreator.class);

        createChangeSetFile = new PipelineCreateChangeSetFile();
        createChangeSetFile.setExcluding(EXCLUSION_PATTERNS);
        createChangeSetFile.setIncluding(INCLUSION_PATTERNS);
    }

    @Test
    void testExecutePolarisCliPipelineSuccess() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_SUCCESS);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualExitCode =
                polarisPipelineCommands.runPolarisCli(POLARIS_CLI_NAME, POLARIS_ARGUMENTS, true, createChangeSetFile);

        assertEquals(STATUS_CODE_SUCCESS, actualExitCode);
    }

    @Test
    void testExecutePolarisCliPipelineException() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenThrow(new IOException());
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        assertThrows(
                IOException.class,
                () -> polarisPipelineCommands.runPolarisCli(
                        POLARIS_CLI_NAME, POLARIS_ARGUMENTS, true, createChangeSetFile));
    }

    @Test
    void testExecutePolarisCliPipelineFailureReturnStatus() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualExitCode =
                polarisPipelineCommands.runPolarisCli(POLARIS_CLI_NAME, POLARIS_ARGUMENTS, true, createChangeSetFile);

        assertEquals(STATUS_CODE_FAILURE, actualExitCode);
    }

    @Test
    void testExecutePolarisCliPipelineFailureDoNotReturnStatus() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisPipelineCommands.runPolarisCli(
                        POLARIS_CLI_NAME, POLARIS_ARGUMENTS, false, createChangeSetFile));
    }

    @Test
    void testExecutePolarisCliPipelineSkipDoNotReturnCode() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(null);

        createChangeSetFile.setReturnSkipCode(Boolean.FALSE);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisPipelineCommands.runPolarisCli(
                        POLARIS_CLI_NAME, POLARIS_ARGUMENTS, false, createChangeSetFile));
    }

    @Test
    void testExecutePolarisCliPipelineSkipReturnCode() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(null);

        createChangeSetFile.setReturnSkipCode(Boolean.TRUE);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualExitCode =
                polarisPipelineCommands.runPolarisCli(POLARIS_CLI_NAME, POLARIS_ARGUMENTS, false, createChangeSetFile);

        assertEquals(STATUS_CODE_SKIP, actualExitCode);
    }

    @Test
    void testExecutePolarisCliPipelineSkipDefaultBehavior() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(null);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualExitCode =
                polarisPipelineCommands.runPolarisCli(POLARIS_CLI_NAME, POLARIS_ARGUMENTS, false, createChangeSetFile);

        assertEquals(STATUS_CODE_SKIP, actualExitCode);
    }

    @Test
    void testCheckForPolarisIssuesSuccess() throws Exception {
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualIssueCount = polarisPipelineCommands.checkForIssues(JOB_TIMEOUT_IN_MINUTES, true);

        assertEquals(NO_ISSUES, actualIssueCount);
    }

    @Test
    void testCheckForPolarisIssuesFailureReturnIssues() throws Exception {
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(SOME_ISSUES);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        int actualIssueCount = polarisPipelineCommands.checkForIssues(JOB_TIMEOUT_IN_MINUTES, true);

        assertEquals(SOME_ISSUES, actualIssueCount);
    }

    @Test
    void testCheckForPolarisIssuesFailureDoNotReturnIssues() throws Exception {
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(SOME_ISSUES);

        PolarisPipelineCommands polarisPipelineCommands =
                new PolarisPipelineCommands(logger, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        assertThrows(
                PolarisIntegrationException.class,
                () -> polarisPipelineCommands.checkForIssues(JOB_TIMEOUT_IN_MINUTES, false));
    }
}

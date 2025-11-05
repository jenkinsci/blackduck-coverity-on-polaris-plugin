package com.blackduck.integration.jenkins.polaris;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blackduck.integration.exception.IntegrationException;
import com.blackduck.integration.jenkins.extensions.ChangeBuildStatusTo;
import com.blackduck.integration.jenkins.extensions.JenkinsIntLogger;
import com.blackduck.integration.jenkins.polaris.extensions.freestyle.FreestyleCreateChangeSetFile;
import com.blackduck.integration.jenkins.polaris.extensions.freestyle.WaitForIssues;
import com.blackduck.integration.jenkins.service.JenkinsBuildService;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PolarisFreestyleCommandsTest {

    private static final String POLARIS_CLI_NAME = "polarisCliName";
    private static final String POLARIS_ARGUMENTS = "polarisArguments";
    private static final String CHANGE_SET_FILE_PATH = "path/to/changeSetFile.txt";
    private static final int STATUS_CODE_SUCCESS = 0;
    private static final int STATUS_CODE_FAILURE = 1;
    private static final int NO_ISSUES = 0;
    private static final int SOME_ISSUES = 1;
    private static final Integer JOB_TIMEOUT_IN_MINUTES = 1;
    private static final String INCLUSION_PATTERNS = "FILES_TO_INCLUDE";
    private static final String EXCLUSION_PATTERNS = "FILES_TO_EXCLUDE";

    private JenkinsIntLogger logger;
    private PolarisCliRunner mockedCliRunner;
    private PolarisIssueChecker mockedIssueChecker;
    private JenkinsBuildService mockedBuildService;
    private ChangeSetFileCreator mockedChangeSetFileCreator;
    private WaitForIssues waitForIssues;
    private FreestyleCreateChangeSetFile createChangeSetFile;

    @BeforeEach
    void beforeEach() {
        logger = JenkinsIntLogger.logToStandardOut();
        mockedCliRunner = mock(PolarisCliRunner.class);
        mockedIssueChecker = mock(PolarisIssueChecker.class);
        mockedBuildService = mock(JenkinsBuildService.class);
        mockedChangeSetFileCreator = mock(ChangeSetFileCreator.class);

        waitForIssues = new WaitForIssues();
        waitForIssues.setBuildStatusForIssues(ChangeBuildStatusTo.FAILURE);
        waitForIssues.setJobTimeoutInMinutes(JOB_TIMEOUT_IN_MINUTES);

        createChangeSetFile = new FreestyleCreateChangeSetFile();
        createChangeSetFile.setChangeSetExclusionPatterns(EXCLUSION_PATTERNS);
        createChangeSetFile.setChangeSetInclusionPatterns(INCLUSION_PATTERNS);
        createChangeSetFile.setBuildStatusOnSkip(ChangeBuildStatusTo.FAILURE);
    }

    @Test
    void testPreserveNullTimeout() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_SUCCESS);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        waitForIssues.setJobTimeoutInMinutes(null);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedIssueChecker).getPolarisIssueCount(null);
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesSuccess() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_SUCCESS);
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(String.class));
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(Exception.class));
        verify(mockedBuildService, Mockito.never()).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliFailure() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_FAILURE);
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildFailed(Mockito.anyString());

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(Exception.class));
        verify(mockedBuildService, Mockito.never()).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliFailureIssues() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenReturn(STATUS_CODE_SUCCESS);
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(SOME_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildAs(waitForIssues.getBuildStatusForIssues());

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.anyString());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(Exception.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliInterrupted() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenThrow(new InterruptedException());
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildInterrupted();

        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.anyString());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(Exception.class));
        verify(mockedBuildService, Mockito.never()).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliUnexpectedException() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenThrow(new IOException());
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildUnstable(Mockito.any(IOException.class));

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.anyString());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(Exception.class));
        verify(mockedBuildService, Mockito.never()).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliIntegrationException() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenThrow(new IntegrationException());
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(CHANGE_SET_FILE_PATH);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildFailed(Mockito.any(IntegrationException.class));

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.anyString());
        verify(mockedBuildService, Mockito.never()).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
    }

    @Test
    void testRunPolarisCliAndCheckForIssuesCliSkipForEmptyChangeSet() throws Exception {
        when(mockedCliRunner.runPolarisCli(POLARIS_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS))
                .thenThrow(new IntegrationException());
        when(mockedIssueChecker.getPolarisIssueCount(JOB_TIMEOUT_IN_MINUTES)).thenReturn(NO_ISSUES);
        when(mockedChangeSetFileCreator.createChangeSetFile(EXCLUSION_PATTERNS, INCLUSION_PATTERNS))
                .thenReturn(null);

        PolarisFreestyleCommands polarisFreestyleCommands = new PolarisFreestyleCommands(
                logger, mockedBuildService, mockedChangeSetFileCreator, mockedCliRunner, mockedIssueChecker);
        polarisFreestyleCommands.runPolarisCliAndCheckForIssues(
                POLARIS_CLI_NAME, POLARIS_ARGUMENTS, createChangeSetFile, waitForIssues);

        verify(mockedBuildService).markBuildAs(Mockito.any(ChangeBuildStatusTo.class));
        verify(mockedCliRunner, Mockito.never()).runPolarisCli(Mockito.any(), Mockito.any(), Mockito.any());
        verify(mockedIssueChecker, Mockito.never()).getPolarisIssueCount(Mockito.any());

        verify(mockedBuildService, Mockito.never()).markBuildInterrupted();
        verify(mockedBuildService, Mockito.never()).markBuildUnstable(Mockito.any());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.anyString());
        verify(mockedBuildService, Mockito.never()).markBuildFailed(Mockito.any(IntegrationException.class));
    }
}

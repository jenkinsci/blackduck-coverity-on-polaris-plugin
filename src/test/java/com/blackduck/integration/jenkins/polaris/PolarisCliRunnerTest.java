package com.blackduck.integration.jenkins.polaris;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.blackduck.integration.jenkins.exception.JenkinsUserFriendlyException;
import com.blackduck.integration.jenkins.extensions.JenkinsIntLogger;
import com.blackduck.integration.jenkins.polaris.extensions.global.PolarisGlobalConfig;
import com.blackduck.integration.jenkins.polaris.extensions.tools.PolarisCli;
import com.blackduck.integration.jenkins.polaris.service.GetPathToPolarisCli;
import com.blackduck.integration.jenkins.polaris.service.PolarisCliArgumentService;
import com.blackduck.integration.jenkins.polaris.service.PolarisEnvironmentService;
import com.blackduck.integration.jenkins.polaris.service.PolarisPhoneHomeService;
import com.blackduck.integration.jenkins.service.JenkinsConfigService;
import com.blackduck.integration.jenkins.service.JenkinsRemotingService;
import com.blackduck.integration.jenkins.wrapper.BlackduckCredentialsHelper;
import com.blackduck.integration.jenkins.wrapper.JenkinsProxyHelper;
import com.blackduck.integration.jenkins.wrapper.JenkinsVersionHelper;
import com.blackduck.integration.log.IntLogger;
import com.blackduck.integration.polaris.common.configuration.PolarisServerConfigBuilder;
import java.util.Collections;
import java.util.HashMap;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PolarisCliRunnerTest {

    private static final String SUCCESSFUL_CLI_NAME = "SuccessfulPolarisCLi";
    private static final String SUCCESSFUL_CLI_HOME = "/path/to/polaris/cli/home/";
    private static final String NULL_HOME_CLI_NAME = "PolarisCLiWithNullHome";
    private static final String EMPTY_HOME_CLI_NAME = "PolarisCLiWithEmptyHome";
    private static final String NONEXISTENT_CLI_NAME = "NonexistentPolarisCli";

    private static final String CHANGE_SET_FILE_PATH = "/path/to/changeSetFile.txt";
    private static final String POLARIS_ARGUMENTS = "analyze -w --incremental $CHANGE_SET_FILE_PATH";

    private IntLogger logger;
    private PolarisEnvironmentService polarisEnvironmentService;
    private PolarisCliArgumentService polarisCliArgumentService;
    private PolarisPhoneHomeService polarisPhoneHomeService;
    private JenkinsRemotingService jenkinsRemotingService;
    private JenkinsConfigService jenkinsConfigService;
    private BlackduckCredentialsHelper blackduckCredentialsHelper;
    private JenkinsProxyHelper jenkinsProxyHelper;
    private JenkinsVersionHelper jenkinsVersionHelper;

    @BeforeEach
    void beforeEach() throws Exception {
        logger = JenkinsIntLogger.logToStandardOut();
        polarisEnvironmentService = new PolarisEnvironmentService(new HashMap<>());
        polarisCliArgumentService = new PolarisCliArgumentService(logger);
        polarisPhoneHomeService = mock(PolarisPhoneHomeService.class);
        jenkinsRemotingService = mock(JenkinsRemotingService.class);
        when(jenkinsRemotingService.tokenizeArgumentString(POLARIS_ARGUMENTS)).thenCallRealMethod();
        when(jenkinsRemotingService.resolveEnvironmentVariables(Mockito.any(), Mockito.any()))
                .thenCallRealMethod();
        when(jenkinsRemotingService.call(Mockito.any(GetPathToPolarisCli.class)))
                .thenReturn("polaris");
        blackduckCredentialsHelper = mock(BlackduckCredentialsHelper.class);
        jenkinsProxyHelper = mock(JenkinsProxyHelper.class);
        jenkinsVersionHelper = mock(JenkinsVersionHelper.class);

        jenkinsConfigService = mock(JenkinsConfigService.class);
        PolarisCli successfulPolarisCli =
                new PolarisCli(SUCCESSFUL_CLI_NAME, SUCCESSFUL_CLI_HOME, Collections.emptyList());
        PolarisCli nullHomePolarisCli = new PolarisCli(NULL_HOME_CLI_NAME, null, Collections.emptyList());
        PolarisCli emptyHomePolarisCli =
                new PolarisCli(EMPTY_HOME_CLI_NAME, StringUtils.EMPTY, Collections.emptyList());
        when(jenkinsConfigService.getInstallationForNodeAndEnvironment(
                        PolarisCli.DescriptorImpl.class, SUCCESSFUL_CLI_NAME))
                .thenReturn(Optional.of(successfulPolarisCli));
        when(jenkinsConfigService.getInstallationForNodeAndEnvironment(
                        PolarisCli.DescriptorImpl.class, NULL_HOME_CLI_NAME))
                .thenReturn(Optional.of(nullHomePolarisCli));
        when(jenkinsConfigService.getInstallationForNodeAndEnvironment(
                        PolarisCli.DescriptorImpl.class, EMPTY_HOME_CLI_NAME))
                .thenReturn(Optional.of(emptyHomePolarisCli));

        PolarisGlobalConfig polarisGlobalConfig = mock(PolarisGlobalConfig.class);
        PolarisServerConfigBuilder polarisServerConfigBuilder = new PolarisServerConfigBuilder()
                .setTimeoutInSeconds(120)
                .setAccessToken("ACCESS-TOKEN")
                .setUrl("http://example.com/polaris");
        when(polarisGlobalConfig.getPolarisServerConfigBuilder(blackduckCredentialsHelper, jenkinsProxyHelper))
                .thenReturn(polarisServerConfigBuilder);
        when(jenkinsConfigService.getGlobalConfiguration(PolarisGlobalConfig.class))
                .thenReturn(Optional.of(polarisGlobalConfig));
    }

    @Test
    void testRunPolarisCli() throws Exception {
        PolarisCliRunner polarisCliRunner = new PolarisCliRunner(
                logger,
                polarisCliArgumentService,
                polarisEnvironmentService,
                polarisPhoneHomeService,
                jenkinsRemotingService,
                jenkinsConfigService,
                blackduckCredentialsHelper,
                jenkinsProxyHelper,
                jenkinsVersionHelper);

        polarisCliRunner.runPolarisCli(SUCCESSFUL_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS);
    }

    @Test
    void testRunPolarisCliEmptyHome() {
        PolarisCliRunner polarisCliRunner = new PolarisCliRunner(
                logger,
                polarisCliArgumentService,
                polarisEnvironmentService,
                polarisPhoneHomeService,
                jenkinsRemotingService,
                jenkinsConfigService,
                blackduckCredentialsHelper,
                jenkinsProxyHelper,
                jenkinsVersionHelper);

        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisCliRunner.runPolarisCli(EMPTY_HOME_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS));
    }

    @Test
    void testRunPolarisCliNullHome() {
        PolarisCliRunner polarisCliRunner = new PolarisCliRunner(
                logger,
                polarisCliArgumentService,
                polarisEnvironmentService,
                polarisPhoneHomeService,
                jenkinsRemotingService,
                jenkinsConfigService,
                blackduckCredentialsHelper,
                jenkinsProxyHelper,
                jenkinsVersionHelper);

        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisCliRunner.runPolarisCli(NULL_HOME_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS));
    }

    @Test
    void testRunPolarisCliNoCliWithName() {
        PolarisCliRunner polarisCliRunner = new PolarisCliRunner(
                logger,
                polarisCliArgumentService,
                polarisEnvironmentService,
                polarisPhoneHomeService,
                jenkinsRemotingService,
                jenkinsConfigService,
                blackduckCredentialsHelper,
                jenkinsProxyHelper,
                jenkinsVersionHelper);

        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisCliRunner.runPolarisCli(NONEXISTENT_CLI_NAME, CHANGE_SET_FILE_PATH, POLARIS_ARGUMENTS));
    }
}

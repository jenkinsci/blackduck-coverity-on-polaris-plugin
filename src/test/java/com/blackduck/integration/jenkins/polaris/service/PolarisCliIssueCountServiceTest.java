package com.blackduck.integration.jenkins.polaris.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blackduck.integration.exception.IntegrationException;
import com.blackduck.integration.jenkins.exception.JenkinsUserFriendlyException;
import com.blackduck.integration.jenkins.extensions.JenkinsIntLogger;
import com.blackduck.integration.polaris.common.cli.PolarisCliResponseUtility;
import com.blackduck.integration.polaris.common.cli.model.CliCommonResponseModel;
import com.blackduck.integration.polaris.common.cli.model.CommonIssueSummary;
import com.blackduck.integration.polaris.common.cli.model.CommonScanInfo;
import com.blackduck.integration.polaris.common.cli.model.CommonToolInfo;
import com.blackduck.integration.polaris.common.service.CountService;
import com.blackduck.integration.polaris.common.service.JobService;
import com.blackduck.integration.rest.HttpUrl;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class PolarisCliIssueCountServiceTest {

    private static final Integer EXPECTED_ISSUE_COUNT = 5;
    private static final Integer VALID_TIMEOUT = 1;
    private static final Integer INVALID_TIMEOUT = -1;
    private static final String VALID_ISSUE_API_URL = "https://www.example.com/api/issues/";
    private static final String SUCCESSFUL_JOB_STATUS_URL = "https://www.example.com/api/jobs/successfuljob/";
    private static final String FAILING_JOB_STATUS_URL = "https://www.example.com/api/jobs/failingjob/";
    private static final String MOCK_JSON = "Json to convert into a mocked ResponseModel";
    private CliCommonResponseModel mockedResponseModel;
    private JenkinsIntLogger mockedLogger;
    private CountService mockedCountService;
    private JobService mockedJobService;
    private PolarisCliResponseUtility mockedPolarisCliResponseUtility;
    private CommonScanInfo mockedScanInfo;
    private CommonToolInfo successfulToolA;
    private CommonToolInfo successfulToolB;
    private CommonToolInfo failingTool;
    private CommonToolInfo invalidTool;

    @BeforeEach
    void beforeEach() throws Exception {
        mockedLogger = mock(JenkinsIntLogger.class);
        mockedCountService = mock(CountService.class);
        mockedJobService = mock(JobService.class);

        mockedPolarisCliResponseUtility = mock(PolarisCliResponseUtility.class);
        mockedResponseModel = mock(CliCommonResponseModel.class);
        when(mockedPolarisCliResponseUtility.getPolarisCliResponseModelFromString(MOCK_JSON))
                .thenReturn(mockedResponseModel);

        mockedScanInfo = mock(CommonScanInfo.class);
        when(mockedResponseModel.getScanInfo()).thenReturn(mockedScanInfo);

        when(mockedCountService.getTotalIssueCountFromIssueApiUrl(new HttpUrl(VALID_ISSUE_API_URL)))
                .thenReturn(EXPECTED_ISSUE_COUNT);

        successfulToolA = new CommonToolInfo();
        successfulToolA.setJobStatusUrl(new HttpUrl(SUCCESSFUL_JOB_STATUS_URL));

        successfulToolB = new CommonToolInfo();
        successfulToolB.setJobStatusUrl(new HttpUrl(SUCCESSFUL_JOB_STATUS_URL));

        failingTool = new CommonToolInfo();
        failingTool.setJobStatusUrl(new HttpUrl(FAILING_JOB_STATUS_URL));

        invalidTool = new CommonToolInfo();

        doThrow(new IntegrationException())
                .when(mockedJobService)
                .waitForJobStateIsCompletedOrDieByUrl(
                        new HttpUrl(FAILING_JOB_STATUS_URL), VALID_TIMEOUT, JobService.DEFAULT_WAIT_INTERVAL);
    }

    @Test
    void testGetCountFromIssueSummary() throws Exception {
        CommonIssueSummary mockedIssueSummary = mock(CommonIssueSummary.class);
        when(mockedIssueSummary.getTotalIssueCount()).thenReturn(EXPECTED_ISSUE_COUNT);
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.of(mockedIssueSummary));

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        Integer actualIssueCount = polarisCliIssueCountService.getIssueCount(VALID_TIMEOUT, MOCK_JSON);

        assertEquals(EXPECTED_ISSUE_COUNT, actualIssueCount);
    }

    @Test
    void testGetCountFromIssueSummaryWithInvalidTimeout() throws Exception {
        CommonIssueSummary mockedIssueSummary = mock(CommonIssueSummary.class);
        when(mockedIssueSummary.getTotalIssueCount()).thenReturn(EXPECTED_ISSUE_COUNT);
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.of(mockedIssueSummary));

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        // Since no polling was done, the timeout shouldn't matter -- rotte APR 2020
        Integer actualIssueCount = polarisCliIssueCountService.getIssueCount(INVALID_TIMEOUT, MOCK_JSON);

        assertEquals(EXPECTED_ISSUE_COUNT, actualIssueCount);
    }

    @Test
    void testGetCountFromPolaris() throws Exception {
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.empty());
        when(mockedScanInfo.getIssueApiUrl()).thenReturn(new HttpUrl(VALID_ISSUE_API_URL));
        when(mockedResponseModel.getTools()).thenReturn(Arrays.asList(successfulToolA, successfulToolB));

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        Integer actualIssueCount = polarisCliIssueCountService.getIssueCount(VALID_TIMEOUT, MOCK_JSON);

        verify(mockedJobService, Mockito.times(2))
                .waitForJobStateIsCompletedOrDieByUrl(
                        new HttpUrl(SUCCESSFUL_JOB_STATUS_URL), VALID_TIMEOUT, JobService.DEFAULT_WAIT_INTERVAL);
        assertEquals(EXPECTED_ISSUE_COUNT, actualIssueCount);
    }

    @Test
    void testGetCountFromPolarisWithInvalidTimeout() throws Exception {
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.empty());
        when(mockedScanInfo.getIssueApiUrl()).thenReturn(new HttpUrl(VALID_ISSUE_API_URL));
        when(mockedResponseModel.getTools()).thenReturn(Collections.emptyList());

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisCliIssueCountService.getIssueCount(INVALID_TIMEOUT, MOCK_JSON));
    }

    @Test
    void testGetCountFromPolarisWithFailingTool() throws Exception {
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.empty());
        when(mockedScanInfo.getIssueApiUrl()).thenReturn(new HttpUrl(VALID_ISSUE_API_URL));
        when(mockedResponseModel.getTools()).thenReturn(Arrays.asList(successfulToolA, failingTool, successfulToolB));

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        assertThrows(
                IntegrationException.class, () -> polarisCliIssueCountService.getIssueCount(VALID_TIMEOUT, MOCK_JSON));
    }

    @Test
    void testGetCountFromPolarisWithInvalidTool() throws Exception {
        when(mockedResponseModel.getIssueSummary()).thenReturn(Optional.empty());
        when(mockedScanInfo.getIssueApiUrl()).thenReturn(new HttpUrl(VALID_ISSUE_API_URL));
        when(mockedResponseModel.getTools()).thenReturn(Arrays.asList(successfulToolA, invalidTool, successfulToolB));

        PolarisCliIssueCountService polarisCliIssueCountService = new PolarisCliIssueCountService(
                mockedLogger, mockedCountService, mockedJobService, mockedPolarisCliResponseUtility);

        assertThrows(
                JenkinsUserFriendlyException.class,
                () -> polarisCliIssueCountService.getIssueCount(VALID_TIMEOUT, MOCK_JSON));
    }
}

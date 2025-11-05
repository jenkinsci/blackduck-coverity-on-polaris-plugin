package com.blackduck.integration.polaris.common.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.blackduck.integration.log.IntLogger;
import com.blackduck.integration.log.LogLevel;
import com.blackduck.integration.log.PrintStreamIntLogger;
import com.blackduck.integration.polaris.common.api.PolarisPagedResourceResponse;
import com.blackduck.integration.polaris.common.api.PolarisPaginationMeta;
import com.blackduck.integration.polaris.common.api.PolarisResource;
import com.blackduck.integration.polaris.common.api.model.JobAttributes;
import com.blackduck.integration.polaris.common.request.PolarisRequestFactory;
import com.blackduck.integration.polaris.common.rest.AccessTokenPolarisHttpClient;
import com.blackduck.integration.rest.HttpUrl;
import com.blackduck.integration.rest.proxy.ProxyInfo;
import com.blackduck.integration.rest.request.Request;
import com.blackduck.integration.rest.response.Response;
import com.blackduck.integration.rest.support.AuthenticationSupport;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatcher;
import org.mockito.Mockito;
import org.opentest4j.AssertionFailedError;

class PolarisServiceTest {

    private static final String ENV_POLARIS_URL = "TEST_POLARIS_URL";
    private static final String ENV_POLARIS_ACCESS_TOKEN = "POLARIS_ACCESS_TOKEN";

    private static final String PAGE_ONE_OFFSET = "0";
    private static final String PAGE_TWO_OFFSET = "1";
    private static final String PAGE_THREE_OFFSET = "2";
    private static final String PAGE_FOUR_OFFSET = "3";

    private final HttpUrl BASE_URL = new HttpUrl("https://google.com");

    public PolarisServiceTest() throws Exception {
        // This constructor is left empty as it's only responsible for handling the HttpUrl exception.
    }

    private static Stream<Arguments> createGetAllMockData() {
        Map<String, String> getAllOnOnePageMap = new HashMap<>();
        getAllOnOnePageMap.put(PAGE_ONE_OFFSET, "jobs_all_on_one_page.json");

        Map<String, String> getAllMultiPageMap = new HashMap<>();
        getAllMultiPageMap.put(PAGE_ONE_OFFSET, "jobs_page_1_of_3.json");
        getAllMultiPageMap.put(PAGE_TWO_OFFSET, "jobs_page_2_of_3.json");
        getAllMultiPageMap.put(PAGE_THREE_OFFSET, "jobs_page_3_of_3.json");

        Map<String, String> lessThanExpectedMap = new HashMap<>(getAllMultiPageMap);
        lessThanExpectedMap.remove(PAGE_THREE_OFFSET);

        Map<String, String> moreThanExpectedMap = new HashMap<>(getAllMultiPageMap);
        moreThanExpectedMap.put(PAGE_TWO_OFFSET, "jobs_page_2_of_4.json");
        moreThanExpectedMap.put(PAGE_THREE_OFFSET, "jobs_page_3_of_4.json");
        moreThanExpectedMap.put(PAGE_FOUR_OFFSET, "jobs_page_4_of_4.json");

        Map<String, String> duplicatedDataMap = new HashMap<>(getAllMultiPageMap);
        duplicatedDataMap.put(PAGE_TWO_OFFSET, "jobs_page_1_of_3.json");

        return Stream.of(
                Arguments.of(getAllOnOnePageMap, 3, 3),
                Arguments.of(getAllMultiPageMap, 1, 3),
                Arguments.of(lessThanExpectedMap, 1, 2),
                Arguments.of(moreThanExpectedMap, 1, 3),
                Arguments.of(duplicatedDataMap, 1, 3));
    }

    @Test
    void createDefaultPolarisGetRequestTest() {
        Request request = PolarisRequestFactory.createDefaultPagedGetRequest(BASE_URL);
        assertNotNull(request);
    }

    @Test
    void executeGetRequestTestIT() throws Exception {
        String testPolarisUrl = System.getenv(ENV_POLARIS_URL);
        String accessToken = System.getenv(ENV_POLARIS_ACCESS_TOKEN);

        assumeTrue(StringUtils.isNotBlank(testPolarisUrl));
        assumeTrue(StringUtils.isNotBlank(accessToken));

        HttpUrl testPolarisHttpUrl = new HttpUrl(testPolarisUrl);
        Gson gson = new Gson();
        IntLogger logger = new PrintStreamIntLogger(System.out, LogLevel.INFO);
        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                logger,
                100,
                ProxyInfo.NO_PROXY_INFO,
                new HttpUrl(testPolarisUrl),
                accessToken,
                gson,
                new AuthenticationSupport());

        PolarisService polarisService = new PolarisService(
                httpClient, new PolarisJsonTransformer(gson, logger), PolarisRequestFactory.DEFAULT_LIMIT);

        HttpUrl apiHttpUrl = testPolarisHttpUrl.appendRelativeUrl("/api/jobs/jobs");

        PolarisPagedResourceResponse<PolarisResource<JobAttributes>> jobsResponse =
                polarisService.executePagedRequest(apiHttpUrl, JobAttributes.class, 0, 1);
        List<PolarisResource<JobAttributes>> jobsList = jobsResponse.getData();
        assertNotNull(jobsList);
        PolarisPaginationMeta meta = jobsResponse.getMeta();
        assertNotNull(meta);
    }

    @ParameterizedTest
    @MethodSource("createGetAllMockData")
    void testGetAll(Map<String, String> offsetsToResults, int pageSize, int expectedTotal) throws Exception {
        HttpUrl apiHttpUrl = BASE_URL.appendRelativeUrl("/api/jobs/jobs");

        AccessTokenPolarisHttpClient polarisHttpClient = mock(AccessTokenPolarisHttpClient.class);
        mockClientBehavior(polarisHttpClient, apiHttpUrl, offsetsToResults, "jobs_no_more_results.json");

        PolarisJsonTransformer polarisJsonTransformer =
                new PolarisJsonTransformer(new Gson(), new PrintStreamIntLogger(System.out, LogLevel.INFO));
        PolarisService polarisService = new PolarisService(polarisHttpClient, polarisJsonTransformer, pageSize);
        List<PolarisResource<JobAttributes>> allPagesResponse = polarisService.getAll(apiHttpUrl, JobAttributes.class);
        assertEquals(expectedTotal, allPagesResponse.size());
    }

    private void mockClientBehavior(
            AccessTokenPolarisHttpClient polarisHttpClient,
            HttpUrl url,
            Map<String, String> offsetsToResults,
            String emptyResultsPage)
            throws Exception {
        for (Map.Entry<String, String> entry : offsetsToResults.entrySet()) {
            Response response = mock(Response.class);
            when(response.getContentString()).thenReturn(getPreparedContentStringFrom(entry.getValue()));

            ArgumentMatcher<Request> isMockedRequest = request -> requestMatches(request, url, entry.getKey());
            when(polarisHttpClient.execute(Mockito.argThat(isMockedRequest))).thenReturn(response);
        }

        Response emptyResponse = mock(Response.class);
        when(emptyResponse.getContentString()).thenReturn(getPreparedContentStringFrom(emptyResultsPage));
        ArgumentMatcher<Request> isOutOfBounds = request -> requestOffsetOutOfBounds(request, url, offsetsToResults);

        when(polarisHttpClient.execute(Mockito.argThat(isOutOfBounds)))
                .thenReturn(emptyResponse)
                .thenThrow(new AssertionFailedError(
                        "Client requested more pages after getting back a page of empty results."));
    }

    private Boolean requestMatches(Request request, HttpUrl url, String offset) {
        if (null != request && request.getUrl().equals(url)) {
            return request.getQueryParameters().get(PolarisRequestFactory.OFFSET_PARAMETER).stream()
                    .allMatch(requestOffset -> requestOffset.equals(offset));
        }
        return false;
    }

    private boolean requestOffsetOutOfBounds(Request request, HttpUrl url, Map<String, String> offsetsToResults) {
        if (null != request && request.getUrl().equals(url)) {
            return request.getQueryParameters().get(PolarisRequestFactory.OFFSET_PARAMETER).stream()
                    .noneMatch(offsetsToResults::containsKey);
        }
        return false;
    }

    private String getPreparedContentStringFrom(String resourceName) throws Exception {
        try (InputStream inputStream = getClass().getResourceAsStream("/PolarisService/" + resourceName)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + resourceName);
            }
            return IOUtils.toString(inputStream, StandardCharsets.UTF_8);
        }
    }
}

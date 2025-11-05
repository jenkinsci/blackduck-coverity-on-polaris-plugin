package com.blackduck.integration.polaris.common.rest;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.blackduck.integration.log.LogLevel;
import com.blackduck.integration.log.PrintStreamIntLogger;
import com.blackduck.integration.rest.HttpMethod;
import com.blackduck.integration.rest.HttpUrl;
import com.blackduck.integration.rest.client.ConnectionResult;
import com.blackduck.integration.rest.proxy.ProxyInfo;
import com.blackduck.integration.rest.request.Request;
import com.blackduck.integration.rest.response.Response;
import com.blackduck.integration.rest.support.AuthenticationSupport;
import com.google.gson.Gson;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccessTokenPolarisHttpClientTestIT {

    private static final String ENV_POLARIS_URL = "TEST_POLARIS_URL";
    private static final String ENV_POLARIS_ACCESS_TOKEN = "POLARIS_ACCESS_TOKEN";

    private static final String VALID_SPEC = "/api/common/v0/branches?page[offset]=0&page[limit]=10";
    private static final String VALID_MIME_TYPE = "application/vnd.api+json";
    private static final String INVALID_MIME_TYPE = "application/x-www-form-urlencoded";

    private HttpUrl baseUrl;
    private String accessToken;
    private AuthenticationSupport authenticationSupport;
    private Gson gson;

    @BeforeEach
    void beforeEach() throws Exception {
        String url = System.getenv(AccessTokenPolarisHttpClientTestIT.ENV_POLARIS_URL);
        assumeTrue(StringUtils.isNotBlank(url));
        baseUrl = new HttpUrl(url);
        accessToken = System.getenv(AccessTokenPolarisHttpClientTestIT.ENV_POLARIS_ACCESS_TOKEN);
        authenticationSupport = new AuthenticationSupport();
        gson = new Gson();
    }

    @Test
    void validRequestTest() throws Exception {
        assumeTrue(StringUtils.isNotBlank(accessToken));

        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                new PrintStreamIntLogger(System.out, LogLevel.INFO),
                300,
                ProxyInfo.NO_PROXY_INFO,
                baseUrl,
                accessToken,
                gson,
                authenticationSupport);

        HttpUrl requestUrl = baseUrl.appendRelativeUrl(AccessTokenPolarisHttpClientTestIT.VALID_SPEC);
        Request request =
                new Request.Builder().method(HttpMethod.GET).url(requestUrl).build();
        try (Response response = httpClient.execute(request)) {
            assertTrue(response.isStatusCodeSuccess(), "Status code was not in the SUCCESS range");
            System.out.println(response.getContentString());
        }
    }

    @Test
    void testSuccessConnectionResult() {
        assumeTrue(StringUtils.isNotBlank(accessToken));

        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                new PrintStreamIntLogger(System.out, LogLevel.INFO),
                300,
                ProxyInfo.NO_PROXY_INFO,
                baseUrl,
                accessToken,
                gson,
                authenticationSupport);
        ConnectionResult connectionResult = httpClient.attemptConnection();
        assertTrue(connectionResult.isSuccess());
    }

    @Test
    void testFailureConnectionResult() {
        assumeTrue(StringUtils.isNotBlank(accessToken));

        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                new PrintStreamIntLogger(System.out, LogLevel.INFO),
                300,
                ProxyInfo.NO_PROXY_INFO,
                baseUrl,
                accessToken + "make it bad",
                gson,
                authenticationSupport);
        ConnectionResult connectionResult = httpClient.attemptConnection();
        assertTrue(connectionResult.isFailure());
    }

    @Test
    void invalidMimeTypeTest() throws Exception {
        assumeTrue(StringUtils.isNotBlank(accessToken));

        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                new PrintStreamIntLogger(System.out, LogLevel.INFO),
                300,
                ProxyInfo.NO_PROXY_INFO,
                baseUrl,
                accessToken,
                gson,
                authenticationSupport);

        HttpUrl requestUrl = baseUrl.appendRelativeUrl(AccessTokenPolarisHttpClientTestIT.VALID_SPEC);
        Request request =
                new Request.Builder().method(HttpMethod.GET).url(requestUrl).build();
        try (Response response = httpClient.execute(request)) {
            assertTrue(response.isStatusCodeError(), "Status code was not an error");
        }
    }
}

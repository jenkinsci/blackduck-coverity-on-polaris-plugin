package com.blackduck.integration.polaris.common.rest;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blackduck.integration.log.LogLevel;
import com.blackduck.integration.log.PrintStreamIntLogger;
import com.blackduck.integration.rest.HttpUrl;
import com.blackduck.integration.rest.RestConstants;
import com.blackduck.integration.rest.proxy.ProxyInfo;
import com.blackduck.integration.rest.response.Response;
import com.blackduck.integration.rest.support.AuthenticationSupport;
import com.google.gson.Gson;
import org.apache.http.client.methods.HttpUriRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class AccessTokenErrorTestIT {

    @Test
    void unauthorizedTest() throws Exception {
        AccessTokenPolarisHttpClient httpClient = new AccessTokenPolarisHttpClient(
                new PrintStreamIntLogger(System.out, LogLevel.INFO),
                300,
                ProxyInfo.NO_PROXY_INFO,
                new HttpUrl("http://www.blackducksoftware.com"),
                "garbage token",
                new Gson(),
                new AuthenticationSupport());

        String authHeader = "Authorization";
        HttpUriRequest request = mock(HttpUriRequest.class);
        when(request.containsHeader(authHeader)).thenReturn(true);
        doNothing().when(request).removeHeaders(authHeader);

        Response response = mock(Response.class);
        when(response.getStatusCode()).thenReturn(RestConstants.UNAUTHORIZED_401);

        httpClient.handleErrorResponse(request, response);
        verify(request, Mockito.times(1)).removeHeaders(authHeader);
        verify(response, Mockito.times(1)).getStatusCode();
    }
}

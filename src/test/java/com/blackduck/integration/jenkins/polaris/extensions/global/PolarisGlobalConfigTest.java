package com.blackduck.integration.jenkins.polaris.extensions.global;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.blackduck.integration.jenkins.wrapper.BlackduckCredentialsHelper;
import com.blackduck.integration.jenkins.wrapper.JenkinsProxyHelper;
import com.blackduck.integration.log.IntLogger;
import com.blackduck.integration.polaris.common.configuration.PolarisServerConfig;
import com.blackduck.integration.polaris.common.configuration.PolarisServerConfigBuilder;
import com.blackduck.integration.polaris.common.rest.AccessTokenPolarisHttpClient;
import com.blackduck.integration.rest.client.ConnectionResult;
import com.blackduck.integration.rest.proxy.ProxyInfo;
import hudson.util.FormValidation;
import hudson.util.ListBoxModel;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import javax.servlet.ServletOutputStream;
import jenkins.model.Jenkins;
import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;
import org.kohsuke.stapler.StaplerRequest;
import org.kohsuke.stapler.StaplerResponse;
import org.kohsuke.stapler.compression.FilterServletOutputStream;
import org.mockito.Mockito;

@WithJenkins
class PolarisGlobalConfigTest {

    private static final String POLARIS_TOKEN = "testToken";
    private static final String POLARIS_URL = "https://polaris.domain.com";
    private static final String INVALID_URL = "polaris.domain.com";
    private static final String POLARIS_CREDENTIALS_ID = "123";
    private static final String POLARIS_TIMEOUT_STRING = "30";
    private static final int POLARIS_TIMEOUT_INT = 30;
    private static final String CONFIG_XML_CONTENTS = "<?xml version='1.1' encoding='UTF-8'?>\n"
            + "<com.blackduck.integration.jenkins.polaris.extensions.global.PolarisGlobalConfig>\n"
            + "  <polarisUrl>https://dev01.dev.polaris.blackduck.com</polarisUrl>\n"
            + "  <polarisCredentialsId>0424ba25-4607-4a81-a809-0220c44d0fc1</polarisCredentialsId>\n"
            + "  <polarisTimeout>120</polarisTimeout>\n"
            + "</com.blackduck.integration.jenkins.polaris.extensions.global.PolarisGlobalConfig>";

    private JenkinsRule jenkinsRule;

    @BeforeEach
    void beforeEach(JenkinsRule rule) {
        jenkinsRule = rule;
    }

    @Test
    void testInvalidUrl() {
        // This config should be found to be invalid (invalid URL)
        PolarisGlobalConfig detectGlobalConfig = new PolarisGlobalConfig();
        FormValidation formValidation =
                detectGlobalConfig.doTestPolarisConnection(INVALID_URL, POLARIS_CREDENTIALS_ID, POLARIS_TIMEOUT_STRING);

        assertEquals(FormValidation.Kind.ERROR, formValidation.kind);
        assertTrue(formValidation.getMessage().contains("valid"));
        assertTrue(formValidation.getMessage().contains("URL"));
    }

    @Test
    void testInvalidCredentialsId() {
        // This config should be found to be invalid (invalid credentials ID)
        PolarisGlobalConfig detectGlobalConfig = new PolarisGlobalConfig();
        FormValidation formValidation =
                detectGlobalConfig.doTestPolarisConnection(POLARIS_URL, POLARIS_CREDENTIALS_ID, POLARIS_TIMEOUT_STRING);

        assertEquals(FormValidation.Kind.ERROR, formValidation.kind);
        assertTrue(formValidation.getMessage().contains("token"));
    }

    @Test
    void testValidConfig() {
        PolarisServerConfigBuilder mockedServerConfigBuilder = mock(PolarisServerConfigBuilder.class);
        when(mockedServerConfigBuilder.setUrl(POLARIS_URL)).thenReturn(mockedServerConfigBuilder);
        when(mockedServerConfigBuilder.setTimeoutInSeconds(POLARIS_TIMEOUT_INT)).thenReturn(mockedServerConfigBuilder);
        PolarisServerConfig mockedServerConfig = mock(PolarisServerConfig.class);
        when(mockedServerConfigBuilder.build()).thenReturn(mockedServerConfig);
        AccessTokenPolarisHttpClient mockedHttpClient = mock(AccessTokenPolarisHttpClient.class);
        when(mockedServerConfig.createPolarisHttpClient(Mockito.any(IntLogger.class)))
                .thenReturn(mockedHttpClient);
        when(mockedHttpClient.attemptConnection()).thenReturn(ConnectionResult.SUCCESS(200));

        // This config should be found to be valid
        PolarisGlobalConfig polarisGlobalConfig = mock(PolarisGlobalConfig.class);
        when(polarisGlobalConfig.createPolarisServerConfigBuilder(
                        Mockito.any(),
                        Mockito.any(),
                        Mockito.eq(POLARIS_URL),
                        Mockito.eq(POLARIS_CREDENTIALS_ID),
                        Mockito.eq(POLARIS_TIMEOUT_INT)))
                .thenReturn(mockedServerConfigBuilder);
        when(polarisGlobalConfig.doTestPolarisConnection(POLARIS_URL, POLARIS_CREDENTIALS_ID, POLARIS_TIMEOUT_STRING))
                .thenCallRealMethod();

        FormValidation formValidation = polarisGlobalConfig.doTestPolarisConnection(
                POLARIS_URL, POLARIS_CREDENTIALS_ID, POLARIS_TIMEOUT_STRING);

        assertEquals(FormValidation.Kind.OK, formValidation.kind);
    }

    @Test
    void testCreatePolarisServerConfigBuilder() {
        BlackduckCredentialsHelper blackduckCredentialsHelper = mock(BlackduckCredentialsHelper.class);
        when(blackduckCredentialsHelper.getApiTokenByCredentialsId(POLARIS_CREDENTIALS_ID))
                .thenReturn(Optional.of(POLARIS_TOKEN));

        JenkinsProxyHelper jenkinsProxyHelper = mock(JenkinsProxyHelper.class);
        when(jenkinsProxyHelper.getProxyInfo(POLARIS_URL)).thenReturn(ProxyInfo.NO_PROXY_INFO);

        PolarisGlobalConfig polarisGlobalConfig = new PolarisGlobalConfig();
        PolarisServerConfigBuilder polarisServerConfigBuilder = polarisGlobalConfig.createPolarisServerConfigBuilder(
                blackduckCredentialsHelper,
                jenkinsProxyHelper,
                POLARIS_URL,
                POLARIS_CREDENTIALS_ID,
                POLARIS_TIMEOUT_INT);

        assertEquals(POLARIS_URL, polarisServerConfigBuilder.getUrl());
        assertEquals(POLARIS_TOKEN, polarisServerConfigBuilder.getAccessToken());
        assertEquals(POLARIS_TIMEOUT_INT, polarisServerConfigBuilder.getTimeoutInSeconds());
    }

    @Test
    void testConfigDotXmlGet() throws Exception {
        PolarisGlobalConfig detectGlobalConfig = new PolarisGlobalConfig();
        StaplerRequest req = mock(StaplerRequest.class);
        StaplerResponse rsp = mock(StaplerResponse.class);
        when(req.getMethod()).thenReturn("GET");

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        ServletOutputStream servletOutputStream =
                new FilterServletOutputStream(byteArrayOutputStream, mock(ServletOutputStream.class));
        when(rsp.getOutputStream()).thenReturn(servletOutputStream);

        File pluginConfigFile = new File(Jenkins.get().getRootDir(), PolarisGlobalConfig.class.getName() + ".xml");
        FileUtils.write(pluginConfigFile, CONFIG_XML_CONTENTS, StandardCharsets.UTF_8);

        // The config file created above should be written to rsp output stream (byteArrayOutputStream)
        detectGlobalConfig.doConfigDotXml(req, rsp);

        assertEquals(CONFIG_XML_CONTENTS, byteArrayOutputStream.toString());
    }

    @Test
    void testConfigDotXmlPost() throws Exception {
        PolarisGlobalConfig detectGlobalConfig = new PolarisGlobalConfig();
        StaplerRequest req = mock(StaplerRequest.class);
        StaplerResponse rsp = mock(StaplerResponse.class);
        when(req.getMethod()).thenReturn("POST");

        BufferedReader reader = new BufferedReader(new StringReader(CONFIG_XML_CONTENTS));
        when(req.getReader()).thenReturn(reader);

        File pluginConfigFile = new File(Jenkins.get().getRootDir(), PolarisGlobalConfig.class.getName() + ".xml");
        assertFalse(pluginConfigFile.exists());

        // the XML read from the request should get saved to the plugin config file
        detectGlobalConfig.doConfigDotXml(req, rsp);

        assertTrue(pluginConfigFile.exists());
        String pluginConfigFileContents = FileUtils.readFileToString(pluginConfigFile, StandardCharsets.UTF_8);
        assertEquals(CONFIG_XML_CONTENTS, pluginConfigFileContents);
    }

    @Test
    void testDoFillPolarisCredentialsIdItems() {
        PolarisGlobalConfig detectGlobalConfig = new PolarisGlobalConfig();
        ListBoxModel listBoxModel = detectGlobalConfig.doFillPolarisCredentialsIdItems();
        assertEquals("- none -", listBoxModel.get(0).name);
        assertEquals("", listBoxModel.get(0).value);
        assertFalse(listBoxModel.get(0).selected);
    }
}

package com.blackduck.integration.jenkins.polaris.extensions.tools;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;

import com.blackduck.integration.jenkins.extensions.JenkinsIntLogger;
import com.blackduck.integration.polaris.common.cli.PolarisDownloadUtility;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.filefilter.TrueFileFilter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.SystemUtils;
import org.junit.jupiter.api.Test;

// If env var TEST_POLARIS_URL is set, testInstall() downloads the Coverity on Polaris CLI from that Polaris server
class FindOrInstallPolarisCliTestIT {

    private static final String POLARIS_URL_ENVVAR_NAME = "TEST_POLARIS_URL";
    private static final int POLARIS_CLI_DOWNLOAD_TIMEOUT_SECONDS = 90;
    private static final String INSTALLATION_DIR_PARENT_PATH = "out/test/polariscli";
    private static final String POLARIS_VERSIONFILE_NAME = "polarisVersion.txt";
    private static final String POLARIS_LINUX_BINARY = "polaris";
    private static final String POLARIS_WINDOWS_BINARY = "polaris.exe";

    @Test
    void testInstall() throws Exception {
        String polarisServerUrl = System.getenv(POLARIS_URL_ENVVAR_NAME);
        assumeTrue(
                StringUtils.isNotBlank(polarisServerUrl),
                "Environment variable TEST_POLARIS_URL is not set. Skipping FindOrInstallPolarisCliTest.testInstall().");

        System.out.printf("Attempting to download Coverity on Polaris CLI from %s\n", polarisServerUrl);
        JenkinsIntLogger jenkinsIntLogger = mock(JenkinsIntLogger.class);
        File requestedInstallationDirParent = new File(INSTALLATION_DIR_PARENT_PATH);
        FileUtils.deleteQuietly(requestedInstallationDirParent); // Force a new download

        // Test
        FindOrInstallPolarisCli findOrInstallPolarisCli = new FindOrInstallPolarisCli(
                jenkinsIntLogger,
                polarisServerUrl,
                POLARIS_CLI_DOWNLOAD_TIMEOUT_SECONDS,
                null,
                0,
                null,
                null,
                null,
                null,
                INSTALLATION_DIR_PARENT_PATH);
        String returnedInstallationDirPath = findOrInstallPolarisCli.call();

        // Verify
        Path versionFile = requestedInstallationDirParent
                .toPath()
                .resolve(PolarisDownloadUtility.POLARIS_CLI_INSTALL_DIRECTORY)
                .resolve(POLARIS_VERSIONFILE_NAME);
        assertTrue(Files.exists(versionFile), "Expected " + versionFile + " to exist but it did not.");

        // Verify bin directory exists
        Path bin = Paths.get(returnedInstallationDirPath).resolve("bin");
        assertTrue(Files.exists(bin), "Expected " + bin + " to exist but it did not.");

        // Verify executable exists
        Path executable;
        if (SystemUtils.IS_OS_WINDOWS) {
            executable = bin.resolve(POLARIS_WINDOWS_BINARY);
        } else {
            executable = bin.resolve(POLARIS_LINUX_BINARY);
        }

        assertTrue(Files.exists(executable), "Expected " + executable + " to exist but it did not.");
    }

    private long countMatchingFilepaths(File dir, String pathSubstring) {
        Collection<File> dirContents = FileUtils.listFilesAndDirs(dir, TrueFileFilter.TRUE, TrueFileFilter.TRUE);
        return dirContents.stream()
                .map(File::getAbsolutePath)
                .filter(filePath -> filePath.contains(pathSubstring))
                .count();
    }
}

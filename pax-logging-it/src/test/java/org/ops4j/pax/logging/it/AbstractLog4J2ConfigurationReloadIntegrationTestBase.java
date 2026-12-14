/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.ops4j.pax.logging.it;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Test;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.logging.PaxLoggingConstants;
import org.ops4j.pax.logging.it.support.Helpers;
import org.osgi.framework.BundleException;
import org.slf4j.LoggerFactory;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.ops4j.pax.exam.CoreOptions.frameworkProperty;
import static org.ops4j.pax.exam.OptionUtils.combine;

/**
 * Checks that a changed external Log4J2 configuration file is picked up through {@code monitorInterval}:
 * a changed level, an added appender and a removed appender. The reload runs on a Log4J2 watcher thread and
 * needs classes from pax-logging-api that the initial configuration does not need (for example
 * {@code org.apache.logging.log4j.simple.internal.SimpleProvider}). Subclasses supply one configuration format each.
 */
public abstract class AbstractLog4J2ConfigurationReloadIntegrationTestBase extends AbstractStdoutInterceptingIntegrationTestBase {

    private static final String LOGGER_NAME = "my.logger";

    /** @return the external configuration file passed to pax-logging. */
    protected abstract File configFile();

    /**
     * @param rootLevel root logger level
     * @param separator text between logger name and level in the console (and file) layout, to tell configurations apart
     * @param appenderFile if not null, a file appender writing to this file in addition to the console appender
     * @return content of the configuration file, with {@code monitorInterval} of 1 second
     */
    protected abstract String configuration(String rootLevel, String separator, File appenderFile);

    protected Option[] reloadOptions() {
        return combine(
                combine(baseConfigure(), defaultLoggingConfig()),

                paxLoggingApi(),
                paxLoggingLog4J2().noStart(),
                eventAdmin(),

                frameworkProperty(PaxLoggingConstants.LOGGING_CFG_PROPERTY_FILE).value(configFile().getAbsolutePath())
        );
    }

    @Test
    public void changedConfigurationFileIsReloaded() throws IOException, InterruptedException, BundleException {
        File appenderFile = new File("target/logs-reload", getClass().getSimpleName() + ".log").getAbsoluteFile();
        appenderFile.getParentFile().mkdirs();
        Files.deleteIfExists(appenderFile.toPath());
        Files.deleteIfExists(configFile().toPath());

        writeConfiguration("info", "---", null);

        Helpers.awaitingConfigurationDone(1, context, () -> {
            try {
                Helpers.paxLoggingLog4j2(context).start();
            } catch (BundleException ignored) {
            }
        });

        LoggerFactory.getLogger(LOGGER_NAME).debug("Before reload");
        assertFalse(readLines().contains(line("---", "Before reload")));

        writeConfiguration("debug", "---", null);
        awaitConsoleLine("---", "After level change", "Changed root level was not picked up");

        writeConfiguration("debug", "---", appenderFile);
        awaitFileLine(appenderFile, "After appender added", "Added appender was not picked up");

        writeConfiguration("debug", "***", null);
        awaitConsoleLine("***", "After appender removed", "Removal of the appender was not picked up");

        // the console already shows the new configuration, so the removed appender must not get this message
        LoggerFactory.getLogger(LOGGER_NAME).debug("Final");
        assertTrue(readLines().contains(line("***", "Final")));
        assertFalse(fileContains(appenderFile, line("---", "Final")));
    }

    protected static String path(File file) {
        // forward slashes are valid on Windows and need no escaping in .properties and JSON
        return file.getAbsolutePath().replace('\\', '/');
    }

    private void writeConfiguration(String rootLevel, String separator, File appenderFile) throws IOException {
        File file = configFile();
        file.getParentFile().mkdirs();
        long previous = file.exists() ? file.lastModified() : System.currentTimeMillis();
        Files.write(file.toPath(), configuration(rootLevel, separator, appenderFile).getBytes(StandardCharsets.UTF_8));
        // the watcher only compares last-modified times, and some file systems / JDKs keep whole seconds only
        file.setLastModified(previous + 10_000L);
    }

    private String line(String separator, String message) {
        return "(" + LOGGER_NAME + ") " + separator + " [DEBUG] " + message;
    }

    private void awaitConsoleLine(String separator, String message, String failure) throws InterruptedException {
        boolean seen = false;
        long deadline = System.currentTimeMillis() + 15_000L;
        while (!seen && System.currentTimeMillis() < deadline) {
            Thread.sleep(500L);
            LoggerFactory.getLogger(LOGGER_NAME).debug(message);
            seen = readLines().contains(line(separator, message));
        }
        assertTrue(failure, seen);
    }

    private void awaitFileLine(File file, String message, String failure) throws IOException, InterruptedException {
        boolean seen = false;
        long deadline = System.currentTimeMillis() + 15_000L;
        while (!seen && System.currentTimeMillis() < deadline) {
            Thread.sleep(500L);
            LoggerFactory.getLogger(LOGGER_NAME).debug(message);
            seen = fileContains(file, line("---", message));
        }
        assertTrue(failure, seen);
    }

    private boolean fileContains(File file, String expectedLine) throws IOException {
        return file.isFile() && Files.readAllLines(file.toPath()).contains(expectedLine);
    }

}

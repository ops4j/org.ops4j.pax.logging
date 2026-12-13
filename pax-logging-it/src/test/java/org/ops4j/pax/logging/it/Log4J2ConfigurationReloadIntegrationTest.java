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
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.logging.PaxLoggingConstants;
import org.ops4j.pax.logging.it.support.Helpers;
import org.osgi.framework.BundleException;
import org.slf4j.LoggerFactory;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.ops4j.pax.exam.CoreOptions.frameworkProperty;
import static org.ops4j.pax.exam.OptionUtils.combine;

/**
 * Checks that a changed external Log4J2 configuration file is picked up through {@code monitorInterval}.
 * The reload runs on a Log4J2 watcher thread and needs classes from pax-logging-api that the initial
 * configuration does not need (for example {@code org.apache.logging.log4j.simple.internal.SimpleProvider}).
 */
@RunWith(PaxExam.class)
public class Log4J2ConfigurationReloadIntegrationTest extends AbstractStdoutInterceptingIntegrationTestBase {

    private static final File CONFIG_FILE = new File("target/configuration/Log4J2ConfigurationReloadIntegrationTest.xml");

    @Configuration
    public Option[] configure() throws IOException {
        return combine(
                combine(baseConfigure(), defaultLoggingConfig()),

                paxLoggingApi(),
                paxLoggingLog4J2().noStart(),
                eventAdmin(),

                frameworkProperty(PaxLoggingConstants.LOGGING_CFG_PROPERTY_FILE).value(CONFIG_FILE.getAbsolutePath())
        );
    }

    @Test
    public void changedConfigurationFileIsReloaded() throws IOException, InterruptedException, BundleException {
        writeConfiguration("info");

        Helpers.awaitingConfigurationDone(1, context, () -> {
            try {
                Helpers.paxLoggingLog4j2(context).start();
            } catch (BundleException ignored) {
            }
        });

        LoggerFactory.getLogger("my.logger").debug("Before reload");
        assertFalse(readLines().contains("(my.logger) --- [DEBUG] Before reload"));

        writeConfiguration("debug");

        boolean reloaded = false;
        long deadline = System.currentTimeMillis() + 15_000L;
        while (!reloaded && System.currentTimeMillis() < deadline) {
            Thread.sleep(500L);
            LoggerFactory.getLogger("my.logger").debug("After reload");
            reloaded = readLines().contains("(my.logger) --- [DEBUG] After reload");
        }

        assertTrue("Configuration file change was not picked up", reloaded);
    }

    private void writeConfiguration(String rootLevel) throws IOException {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<Configuration monitorInterval=\"1\">\n"
                + "  <Appenders>\n"
                + "    <Console name=\"console\">\n"
                + "      <PatternLayout pattern=\"(%c) --- [%p] %m%n\" />\n"
                + "    </Console>\n"
                + "  </Appenders>\n"
                + "  <Loggers>\n"
                + "    <Root level=\"" + rootLevel + "\">\n"
                + "      <AppenderRef ref=\"console\" />\n"
                + "    </Root>\n"
                + "  </Loggers>\n"
                + "</Configuration>\n";
        CONFIG_FILE.getParentFile().mkdirs();
        long previous = CONFIG_FILE.exists() ? CONFIG_FILE.lastModified() : System.currentTimeMillis();
        Files.write(CONFIG_FILE.toPath(), xml.getBytes(StandardCharsets.UTF_8));
        // the watcher only compares last-modified times, and some file systems / JDKs keep whole seconds only
        CONFIG_FILE.setLastModified(previous + 10_000L);
    }

}

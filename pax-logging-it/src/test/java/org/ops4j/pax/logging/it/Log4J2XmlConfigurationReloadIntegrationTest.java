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

import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;

@RunWith(PaxExam.class)
public class Log4J2XmlConfigurationReloadIntegrationTest extends AbstractLog4J2ConfigurationReloadIntegrationTestBase {

    private static final File CONFIG_FILE = new File("target/configuration/Log4J2XmlConfigurationReloadIntegrationTest.xml");

    @Configuration
    public Option[] configure() {
        return reloadOptions();
    }

    @Override
    protected File configFile() {
        return CONFIG_FILE;
    }

    @Override
    protected String configuration(String rootLevel, String separator, File appenderFile) {
        String pattern = "(%c) " + separator + " [%p] %m%n";
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<Configuration monitorInterval=\"1\">\n")
                .append("  <Appenders>\n")
                .append("    <Console name=\"console\"><PatternLayout pattern=\"").append(pattern).append("\" /></Console>\n");
        if (appenderFile != null) {
            xml.append("    <File name=\"file\" fileName=\"").append(path(appenderFile)).append("\">")
                    .append("<PatternLayout pattern=\"").append(pattern).append("\" /></File>\n");
        }
        xml.append("  </Appenders>\n")
                .append("  <Loggers>\n")
                .append("    <Root level=\"").append(rootLevel).append("\">\n")
                .append("      <AppenderRef ref=\"console\" />\n");
        if (appenderFile != null) {
            xml.append("      <AppenderRef ref=\"file\" />\n");
        }
        xml.append("    </Root>\n")
                .append("  </Loggers>\n")
                .append("</Configuration>\n");
        return xml.toString();
    }

}

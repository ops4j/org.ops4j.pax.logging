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

import static org.ops4j.pax.exam.CoreOptions.mavenBundle;
import static org.ops4j.pax.exam.OptionUtils.combine;

@RunWith(PaxExam.class)
public class Log4J2JsonConfigurationReloadIntegrationTest extends AbstractLog4J2ConfigurationReloadIntegrationTestBase {

    private static final File CONFIG_FILE = new File("target/configuration/Log4J2JsonConfigurationReloadIntegrationTest.json");

    @Configuration
    public Option[] configure() {
        return combine(
                reloadOptions(),

                paxLoggingLog4J2Extra(),

                mavenBundle("com.fasterxml.jackson.core", "jackson-annotations").versionAsInProject(),
                mavenBundle("com.fasterxml.jackson.core", "jackson-core").versionAsInProject(),
                mavenBundle("com.fasterxml.jackson.core", "jackson-databind").versionAsInProject()
        );
    }

    @Override
    protected File configFile() {
        return CONFIG_FILE;
    }

    @Override
    protected String configuration(String rootLevel, String separator, File appenderFile) {
        String layout = "\"PatternLayout\": { \"pattern\": \"(%c) " + separator + " [%p] %m%n\" }";
        StringBuilder json = new StringBuilder();
        json.append("{ \"configuration\": { \"monitorInterval\": \"1\",\n")
                .append("  \"appenders\": {\n")
                .append("    \"Console\": { \"name\": \"console\", ").append(layout).append(" }");
        if (appenderFile != null) {
            json.append(",\n    \"File\": { \"name\": \"file\", \"fileName\": \"").append(path(appenderFile)).append("\", ")
                    .append(layout).append(" }");
        }
        json.append("\n  },\n")
                .append("  \"loggers\": { \"root\": { \"level\": \"").append(rootLevel).append("\", ")
                .append("\"AppenderRef\": [ { \"ref\": \"console\" }");
        if (appenderFile != null) {
            json.append(", { \"ref\": \"file\" }");
        }
        json.append(" ] } }\n")
                .append("} }\n");
        return json.toString();
    }

}

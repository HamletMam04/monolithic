package com.restaurant.ordermanager.acceptance;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Entry point for the acceptance tests, picked up by {@code mvn test} like any other test class.
 *
 * <ul>
 *   <li>{@code @Suite} + {@code @IncludeEngines("cucumber")}: run this suite with the Cucumber engine.</li>
 *   <li>{@code @SelectClasspathResource("features")}: run every {@code .feature} file in
 *       {@code src/test/resources/features}.</li>
 *   <li>GLUE: where to find the step definitions (Java methods behind each Gherkin line).</li>
 *   <li>PLUGIN: print readable output and write an HTML report to
 *       {@code target/cucumber-report.html}.</li>
 * </ul>
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.restaurant.ordermanager.acceptance")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, html:target/cucumber-report.html")
public class CucumberTest {
}

package com.restaurant.ordermanager.acceptance;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Tells Cucumber how to start Spring: the <b>whole</b> application on a random free port, with
 * the real H2 database and the sample menu. Scenarios talk to it over real HTTP, exactly like a
 * client would, so they exercise every layer end to end.
 *
 * <p>The context is started once and shared by all scenarios (fast), so scenarios must not depend
 * on each other's data. They track the ids of the orders they create, and they never change the
 * sample menu items.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CucumberSpringConfiguration {
}

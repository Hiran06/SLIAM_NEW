package com.r3.manawan.cucumber

import io.cucumber.junit.Cucumber
import io.cucumber.junit.CucumberOptions
import org.junit.runner.RunWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Configuration

@RunWith(Cucumber::class)
@Configuration
@CucumberOptions(
    features = ["src/integration-test/resources/cucumber"],
    plugin = ["pretty", "html:target/cucumber-report.html", "json:target/cucumber-report.json"]
//    tags = "@InvestorTests"
)
open class CucumberIntegrationTests {
}

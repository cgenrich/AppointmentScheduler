package com.example.slabiak.appointmentscheduler.ui;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.testcontainers.containers.BrowserWebDriverContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.File;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ContextConfiguration(initializers = LoginPageIT.Initializer.class)
@ActiveProfiles("integration-test")
public class LoginPageIT {

    @LocalServerPort
    private int port;

    @Container
    public BrowserWebDriverContainer<?> chrome = new BrowserWebDriverContainer<>()
            .withRecordingMode(BrowserWebDriverContainer.VncRecordingMode.RECORD_ALL, new File("./target/"))
            .withCapabilities(new ChromeOptions());

    @Test
    public void shouldShowLoginPageAndSuccessfullyLoginToAdminAccountUsingAdminCredentials() {
        RemoteWebDriver driver = chrome.getWebDriver();
        driver.get("http://host.testcontainers.internal:" + port + "/");

        WebElement elementById = driver.findElement(By.id("login-form"));
        driver.findElement(By.id("username")).sendKeys("admin");
        driver.findElement(By.id("password")).sendKeys("qwerty123");
        driver.findElement(By.tagName("button")).click();

        WebElement appointments = driver.findElement(By.linkText("Appointments"));

        assertNotNull(elementById);
        assertNotNull(appointments);
    }

    @Test
    public void shouldLoginAsRetailCustomerAndSuccessfullyBookNewAppointment() {
        RemoteWebDriver driver = chrome.getWebDriver();
        driver.get("http://host.testcontainers.internal:" + port + "/");
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(30));

        driver.findElement(By.id("username")).sendKeys("customer_r");
        driver.findElement(By.id("password")).sendKeys("qwerty123");
        driver.findElement(By.tagName("button")).click();

        driver.findElement(By.linkText("Appointments")).click();
        driver.findElement(By.linkText("New appointment")).click();
        driver.findElement(By.linkText("Select")).click();
        driver.findElement(By.linkText("Select")).click();
        driver.findElement(By.xpath("//*[@id=\"calendar\"]/div[1]/div[2]/div/button[2]/span")).click();

        boolean result = false;
        int attempts = 0;
        while (attempts < 3) {
            try {
                driver.findElement(By.xpath("//*[@id=\"calendar\"]/div[2]/div/div/table/tbody/tr[2]/td[1]")).click();
                result = true;
                break;
            } catch (StaleElementReferenceException e) {
                // Retry
            }
            attempts++;
        }

        driver.findElement(By.xpath("/html/body/div[2]/div/div/table/tbody/tr[8]/td/form/button")).click();

        WebElement table = driver.findElement(By.id("appointments"));
        WebElement tableBody = table.findElement(By.tagName("tbody"));
        int rowCount = tableBody.findElements(By.tagName("tr")).size();
        assertTrue(result);
        assertEquals(1, rowCount);
    }

    public static class Initializer implements org.springframework.context.ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext applicationContext) {
            applicationContext.addApplicationListener((ApplicationListener<WebServerInitializedEvent>) event -> {
                org.testcontainers.Testcontainers.exposeHostPorts(event.getWebServer().getPort());
            });
        }
    }
}
package org.example;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class WebAppTester {

    private WebDriver driver;
    private final String testUrl;
    private final Map<String, List<String>> testResults;
    private final List<DeviceConfig> devices;

    public static class DeviceConfig {
        public final String name;
        public final int width;
        public final int height;
        public final String type;

        public DeviceConfig(String name, int width, int height) {
            this.name = name;
            this.width = width;
            this.height = height;
            if (width <= 600) this.type = "Мобильный";
            else if (width <= 1024) this.type = "Планшет";
            else this.type = "Десктоп";
        }
    }

    public WebAppTester(String testUrl) {
        this.testUrl = testUrl;
        this.testResults = new LinkedHashMap<>();
        this.devices = initDevices();
        createDirectories();
    }

    private List<DeviceConfig> initDevices() {
        return Arrays.asList(
                new DeviceConfig("Desktop Full HD", 1920, 1080),
                new DeviceConfig("Desktop HD Ready", 1366, 768),
                new DeviceConfig("Tablet iPad Pro", 1024, 1366),
                new DeviceConfig("Tablet iPad", 768, 1024),
                new DeviceConfig("Mobile iPhone 14", 390, 844),
                new DeviceConfig("Mobile Pixel 7", 412, 915),
                new DeviceConfig("Mobile Samsung", 360, 780)
        );
    }

    private void createDirectories() {
        try {
            Files.createDirectories(Paths.get("screenshots"));
            Files.createDirectories(Paths.get("test-output"));
        } catch (IOException e) {
            System.err.println("Не удалось создать директории: " + e.getMessage());
        }
    }

    public void runFullTest() {
        try {
            WebDriverManager.chromedriver().setup();
            ChromeOptions options = new ChromeOptions();
            options.addArguments("--remote-allow-origins=*");
            driver = new ChromeDriver(options);

            System.out.println("НАЧАЛО ТЕСТИРОВАНИЯ\n");

            for (DeviceConfig device : devices) {
                testDevice(device);
            }

            generateHtmlReport();
            printSummary();

        } catch (Exception e) {
            System.err.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    private void testDevice(DeviceConfig device) {
        System.out.println("📱 Тестирование: " + device.name);
        System.out.println("   Размер: " + device.width + "x" + device.height);
        System.out.print("   Статус: ");

        List<String> issues = new ArrayList<>();

        try {
            driver.manage().window().setSize(new Dimension(device.width, device.height));
            driver.get(testUrl);
            Thread.sleep(2000);

            checkLayout(device, issues);
            checkButtons(device, issues);
            checkTextSize(device, issues);

            takeScreenshot(device.name);
            testResults.put(device.name, issues);

            if (issues.isEmpty()) {
                System.out.println("УСПЕШНО");
            } else {
                System.out.println("" + issues.size() + " проблем(ы)");
                for (String issue : issues) {
                    System.out.println("      • " + issue);
                }
            }

        } catch (Exception e) {
            issues.add("Ошибка: " + e.getMessage());
            testResults.put(device.name, issues);
            System.out.println("ОШИБКА");
        }

        System.out.println();
    }

    private void checkLayout(DeviceConfig device, List<String> issues) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        Long scrollWidth = (Long) js.executeScript("return document.documentElement.scrollWidth");
        Long clientWidth = (Long) js.executeScript("return document.documentElement.clientWidth");

        if (scrollWidth > clientWidth + 5) {
            issues.add("Горизонтальный скроллинг: контент шире на " + (scrollWidth - clientWidth) + "px");
        }
    }

    private void checkButtons(DeviceConfig device, List<String> issues) {
        if (device.type.equals("Мобильный")) {
            List<WebElement> buttons = driver.findElements(By.cssSelector("button, .btn"));
            for (WebElement button : buttons) {
                if (button.isDisplayed()) {
                    int width = button.getSize().getWidth();
                    int height = button.getSize().getHeight();
                    if (width < 44 || height < 44) {
                        issues.add("Кнопка太小 (" + width + "x" + height + "px) для тач-взаимодействия");
                        break;
                    }
                }
            }
        }
    }

    private void checkTextSize(DeviceConfig device, List<String> issues) {
        try {
            WebElement body = driver.findElement(By.tagName("body"));
            String fontSize = body.getCssValue("font-size");
            if (fontSize != null && fontSize.contains("px")) {
                int size = Integer.parseInt(fontSize.replace("px", ""));
                if (device.type.equals("Мобильный") && size < 14) {
                    issues.add("Размер шрифта (" + size + "px) маловат для мобильных");
                }
            }
        } catch (Exception e) {}
    }

    private void takeScreenshot(String deviceName) {
        try {
            TakesScreenshot ts = (TakesScreenshot) driver;
            byte[] screenshot = ts.getScreenshotAs(OutputType.BYTES);
            String filename = "screenshots/" + deviceName.replace(" ", "_") + ".png";
            Files.write(Paths.get(filename), screenshot);
        } catch (Exception e) {
            System.err.println("Не удалось сохранить скриншот: " + e.getMessage());
        }
    }

    private void generateHtmlReport() throws IOException {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String reportPath = "test-output/responsive_test_report_" + timestamp + ".html";

        try (FileWriter writer = new FileWriter(reportPath)) {
            writer.write(buildHtmlReport());
        }

        System.out.println("HTML отчёт: " + reportPath);
        Files.copy(Paths.get(reportPath), Paths.get("responsive_test_report.html"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private String buildHtmlReport() {
        long totalIssues = testResults.values().stream().mapToLong(List::size).sum();
        long devicesWithIssues = testResults.values().stream().filter(l -> !l.isEmpty()).count();

        return "<!DOCTYPE html>\n" +
                "<html>\n<head>\n" +
                "<meta charset=\"UTF-8\">\n" +
                "<title>Отчёт по адаптивности</title>\n" +
                "<style>\n" +
                "body { font-family: Arial; margin: 20px; background: #f0f0f0; }\n" +
                ".container { max-width: 1000px; margin: 0 auto; background: white; padding: 20px; border-radius: 10px; }\n" +
                "h1 { color: #333; border-bottom: 3px solid #4CAF50; }\n" +
                ".summary { background: #e3f2fd; padding: 15px; border-radius: 5px; margin: 20px 0; }\n" +
                ".device { border: 1px solid #ddd; margin: 10px 0; border-radius: 5px; }\n" +
                ".device-header { padding: 10px; background: #f5f5f5; font-weight: bold; }\n" +
                ".device-header.success { background: #d4edda; color: #155724; }\n" +
                ".device-header.issues { background: #f8d7da; color: #721c24; }\n" +
                ".issue { background: #fff3cd; padding: 8px; margin: 5px; border-left: 4px solid #ffc107; }\n" +
                ".recommendation { background: #d1ecf1; padding: 15px; margin-top: 20px; border-radius: 5px; }\n" +
                "</style>\n</head>\n<body>\n" +
                "<div class='container'>\n" +
                "<h1>Отчёт по адаптивности веб-приложения</h1>\n" +
                "<p><strong>Тестируемый URL:</strong> " + testUrl + "</p>\n" +
                "<p><strong>Дата:</strong> " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")) + "</p>\n" +
                "<div class='summary'>\n" +
                "<h3>Статистика</h3>\n" +
                "<p>Всего устройств: " + testResults.size() + "</p>\n" +
                "<p>Устройств с проблемами: " + devicesWithIssues + "</p>\n" +
                "<p>Всего проблем: " + totalIssues + "</p>\n" +
                "</div>\n";
    }

    private void printSummary() {
        System.out.println("\n═══════════════════════════════════════════════════════════");
        System.out.println("  ИТОГИ ТЕСТИРОВАНИЯ");
        System.out.println("═══════════════════════════════════════════════════════════");

        int totalProblems = 0;
        for (Map.Entry<String, List<String>> entry : testResults.entrySet()) {
            int count = entry.getValue().size();
            totalProblems += count;
            String status = count == 0 ? "✓" : "✗";
            System.out.println(status + " " + entry.getKey() + ": " + count + " проблем");
        }

        System.out.println("───────────────────────────────────────────────────────────");
        System.out.println("Всего проблем: " + totalProblems);

        if (totalProblems == 0) {
            System.out.println("Отлично! Адаптивный дизайн работает корректно!");
        } else {
            System.out.println("Требуется доработка адаптивного дизайна");
        }
        System.out.println("═══════════════════════════════════════════════════════════");
    }
}
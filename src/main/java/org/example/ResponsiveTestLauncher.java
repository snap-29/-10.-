package org.example;

public class ResponsiveTestLauncher {

    public static void main(String[] args) {
        System.out.println("═══════════════════════════════════════════════════════════");
        System.out.println("     ТЕСТИРОВАНИЕ АДАПТИВНОСТИ ВЕБ-ПРИЛОЖЕНИЯ");
        System.out.println("═══════════════════════════════════════════════════════════");
        System.out.println();

        String testUrl = "https://www.wikipedia.org";

        if (args.length > 0) {
            testUrl = args[0];
        }

        System.out.println("Тестируемый URL: " + testUrl);
        System.out.println("Браузер: Chrome");
        System.out.println();

        WebAppTester tester = new WebAppTester(testUrl);
        tester.runFullTest();

        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════");
        System.out.println("     ТЕСТИРОВАНИЕ ЗАВЕРШЕНО");
        System.out.println("═══════════════════════════════════════════════════════════");
    }
}
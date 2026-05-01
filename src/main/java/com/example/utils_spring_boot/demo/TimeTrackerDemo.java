package com.example.utils_spring_boot.demo;

import com.example.utils_spring_boot.utils.TimeTracker;
import java.io.IOException;

public class TimeTrackerDemo {

    public void demonstrateUsage() {
        // 1. 使用不抛出检查异常的版本（异常被包装为RuntimeException）
        TimeTracker.track("简单任务", () -> {
            Thread.sleep(1000);
            return "完成";
        });

        // 2. 使用可能抛出异常的版本
        try {
            TimeTracker.trackThrows("可能失败的任务", () -> {
                if (Math.random() < 0.5) {
                    throw new IOException("模拟IO异常");
                }
                return "成功";
            });
        } catch (Exception e) {
            // 处理异常
            e.printStackTrace();
        }

        // 3. 嵌套使用示例
        try {
            TimeTracker.trackThrows("复杂流程", () -> {
                // 子任务1：使用不抛出异常的版本
                TimeTracker.track("子任务1", () -> {
                    Thread.sleep(500);
                });

                // 子任务2：使用抛出异常的版本
                return TimeTracker.trackThrows("子任务2", () -> {
                    Thread.sleep(500);
                    return "全部完成";
                });
            });
        } catch (Exception e) {
            // 处理异常
            e.printStackTrace();
        }

        // 4. try-with-resources 示例
        try (TimeTracker tracker = TimeTracker.of("资源管理演示")) {
            // 模拟资源操作
            performResourceIntensiveTask();
        }

        // 5. 多资源管理的try-with-resources
        try (TimeTracker tracker1 = TimeTracker.of(
            "第一阶段"); TimeTracker tracker2 = TimeTracker.of(
            "第二阶段");
            // 可以同时管理其他资源
            CustomResource resource = acquireResource()) {
            processResourcesSequentially(resource);
        } catch (Exception e) {
            // 异常处理
            e.printStackTrace();
        }

        // 6. 忽略返回值的try-with-resources
        try (TimeTracker ignored = TimeTracker.of("后台任务")) {
            performBackgroundTask();
        }
    }

    // 辅助方法（仅作示例）
    private void performResourceIntensiveTask() {
        try {
            Thread.sleep(1000);
            System.out.println("资源密集型任务完成");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private CustomResource acquireResource() {
        return new CustomResource();
    }

    private void processResourcesSequentially(CustomResource resource) {
        // 处理资源的示例方法
        resource.process();
    }

    private void performBackgroundTask() {
        // 后台任务示例
        System.out.println("执行后台任务");
    }

    // 模拟自定义资源类
    private static class CustomResource implements AutoCloseable {

        public void process() {
            System.out.println("处理资源");
        }

        @Override
        public void close() {
            System.out.println("关闭资源");
        }
    }
}
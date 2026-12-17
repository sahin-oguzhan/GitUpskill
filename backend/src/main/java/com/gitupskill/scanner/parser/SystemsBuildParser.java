package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses native/embedded build configurations (CMake, Make, Meson, Bazel, Zig)
 * to classify systems programming, Linux/kernel/eBPF, embedded firmware, and Zig/ASM/WASM signals.
 */
@Component
public class SystemsBuildParser implements ArtifactParser {

    private static final List<String> IGNORED_SEGMENTS = List.of(
            "node_modules/", "vendor/", ".git/", "dist/", "target/", ".terraform/");

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.SYSTEMS_BUILD;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        for (String ignored : IGNORED_SEGMENTS) {
            if (lower.startsWith(ignored) || lower.contains("/" + ignored)) {
                return false;
            }
        }
        String fileName = lower.contains("/") ? lower.substring(lower.lastIndexOf('/') + 1) : lower;
        return fileName.equals("cmakelists.txt")
                || fileName.equals("makefile")
                || fileName.equals("gnumakefile")
                || fileName.equals("meson.build")
                || fileName.equals("build")
                || fileName.equals("build.bazel")
                || fileName.equals("build.zig")
                || fileName.equals("kbuild");
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String normalizedPath = file.filePath().replace('\\', '/');
        String lowerPath = normalizedPath.toLowerCase(Locale.ROOT);
        String fileName = lowerPath.contains("/")
                ? lowerPath.substring(lowerPath.lastIndexOf('/') + 1)
                : lowerPath;
        String lower = file.content().toLowerCase(Locale.ROOT);

        List<DetectedSkillSignal> signals = new ArrayList<>();

        boolean zigBuild = fileName.equals("build.zig")
                || lower.contains("std.build")
                || lower.contains("b.addexecutable")
                || lower.contains("b.addmodule")
                || (lower.contains("@import(\"std\")") && lower.contains(".zig"));
        if (zigBuild) {
            int zigBonus = containsAny(lower, "wasm32", "freestanding", "wasm") ? 55 : 30;
            if (lower.contains("addtest") || lower.contains("b.addtest")) {
                zigBonus += 15;
            }
            signals.add(signal("zig-asm-wasm", file, 270, zigBonus,
                    "Zig low-level / WebAssembly build configuration"));
            return signals;
        }

        boolean kernelHint = fileName.equals("kbuild") || containsAny(lower,
                "obj-m", "kbuild", "linux/module.h", "module_init", "libbpf",
                "bpf_program", "bpf_", "ebpf", "io_uring", "linux/kernel.h", "vmlinux");
        boolean embeddedHint = containsAny(lower,
                "freertos", "zephyr", "platformio", "espidf", "esp-idf", "idf_component",
                "stm32", "stm32cube", "pico-sdk", "pico_sdk", "arduino", "arm-none-eabi",
                "cortex-m", "xtensa", "riscv32", "avr-gcc", "nrf5", "nrf52", "mbed",
                "openocd", "west build", "memory.x");
        boolean rtosHint = containsAny(lower,
                "freertos", "zephyr", "cmsis-rtos", "rt-thread", "nuttx",
                "threadx", "espidf", "esp-idf", "idf_component");

        if (embeddedHint) {
            int embeddedBonus = containsAny(lower, "project(", "cmake_minimum_required", "set(project_name") ? 40 : 30;
            signals.add(signal("embedded-c", file, 230, embeddedBonus,
                    "Embedded C/C++ firmware build configuration"));
            if (rtosHint) {
                signals.add(signal("embedded-rtos", file, 270, 45,
                        "RTOS firmware build targets (FreeRTOS/Zephyr/ESP-IDF)"));
            }
            return signals;
        }

        if (kernelHint) {
            int kernelBonus = containsAny(lower, "obj-m", "linux/module.h", "libbpf", "bpf_program", "io_uring") ? 55 : 35;
            signals.add(signal("linux-kernel-ebpf", file, 290, kernelBonus,
                    "Linux kernel module / eBPF build configuration"));
            return signals;
        }

        boolean roboticsMiddleware = containsAny(lower,
                "ament_cmake", "rclcpp", "catkin", "roscpp", "moveit",
                "px4", "ardupilot", "micro_ros", "microros");
        boolean roboticsVisionOrSim = containsAny(lower,
                "opencv", "eigen3", "pcl", "gazebo", "gz-sim", "ignition", "octomap", "ompl", "ros2");
        if (roboticsMiddleware || roboticsVisionOrSim) {
            int roboticsBonus = containsAny(lower, "ament_cmake", "rclcpp", "catkin", "opencv", "eigen3") ? 55 : 35;
            signals.add(signal("c-cpp-systems", file, 230, roboticsBonus,
                    "Robotics / Computer Vision C++ build (ROS/OpenCV/Eigen/PCL)"));
            if (roboticsMiddleware) {
                signals.add(signal("embedded-rtos", file, 270, 45,
                        "Robotics middleware / real-time control (ROS/ROS2/PX4/ArduPilot)"));
            }
            return signals;
        }

        int nativeBonus = fileName.equals("cmakelists.txt") ? 35 : 25;
        if (containsAny(lower, "c++20", "c++23", "std=c++20", "std=c++23", "fsanitize", "-wall", "-wextra")) {
            nativeBonus += 25;
        }
        signals.add(signal("c-cpp-systems", file, 210, nativeBonus,
                "Native C/C++ systems build configuration (" + fileName + ")"));
        return signals;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.SYSTEMS_BUILD, base, bonus, summary);
    }
}

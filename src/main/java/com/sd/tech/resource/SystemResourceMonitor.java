package com.sd.tech.resource;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;

import com.sun.management.OperatingSystemMXBean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class SystemResourceMonitor {

    private static final Logger log =
            LoggerFactory.getLogger(SystemResourceMonitor.class);

    private final OperatingSystemMXBean osBean =
            (OperatingSystemMXBean)
                    ManagementFactory.getOperatingSystemMXBean();

    private final MemoryMXBean memoryBean =
            ManagementFactory.getMemoryMXBean();

    @Scheduled(fixedRate = 50000)
    public void monitorResources() {

        // CPU usage
        double cpuUsage = osBean.getCpuLoad() * 100;

        // Heap memory
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();

        long heapUsed = heap.getUsed() / (1024 * 1024);
        long heapMax = heap.getMax() / (1024 * 1024);
        long heapCommitted = heap.getCommitted() / (1024 * 1024);

        // Non-heap memory
        MemoryUsage nonHeap = memoryBean.getNonHeapMemoryUsage();

        long nonHeapUsed = nonHeap.getUsed() / (1024 * 1024);

        // Threads
        int threadCount = ManagementFactory
                .getThreadMXBean().getThreadCount();

        log.info(
            " ******* SYSTEM_MONITOR ******** | CPU={} % | HEAP_USED={} MB | " +
            "HEAP_MAX={} MB | HEAP_COMMITTED={} MB | " +
            "NON_HEAP_USED={} MB | THREADS={}",
            String.format("%.2f", cpuUsage),
            heapUsed,
            heapMax,
            heapCommitted,
            nonHeapUsed,
            threadCount
        );
    }
}
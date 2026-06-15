package com.soear;

import org.cloudsimplus.vms.Vm;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SelfOptimisationMonitor
 *
 * Implements the self-optimisation layer of SOEAR.
 *
 * After every scheduling interval, computes the load imbalance degree (LB)
 * using equation 3.3:
 *
 *   LB = (max(ui) - min(ui)) / avg(ui)
 *
 * Also records utilisation snapshots during simulation so we can
 * compute accurate average CPU utilisation at the end.
 */
public class SelfOptimisationMonitor {

    private static final double LB_THRESHOLD        = 0.5;
    private static final double OVERLOAD_THRESHOLD  = 0.8;
    private static final double UNDERLOAD_THRESHOLD = 0.2;

    private int    checkCount    = 0;
    private int    reallocCount  = 0;
    private double utilSum       = 0.0;
    private int    utilSnapshots = 0;
    private double lastLB        = 0.0;

    /**
     * One monitoring cycle — called after each scheduling interval.
     */
    public void monitor(List<Vm> vms, double simTime) {
        if (vms == null || vms.isEmpty()) return;

        checkCount++;

        // Record utilisation snapshot for averaging
        double avgUtil = vms.stream()
                .mapToDouble(Vm::getCpuPercentUtilization)
                .average()
                .orElse(0.0);
        utilSum += avgUtil;
        utilSnapshots++;

        lastLB = computeLoadImbalance(vms);

        if (lastLB > LB_THRESHOLD) {
            reallocCount++;
            List<Vm> overloaded  = vms.stream()
                    .filter(vm -> vm.getCpuPercentUtilization() > OVERLOAD_THRESHOLD)
                    .collect(Collectors.toList());
            List<Vm> underloaded = vms.stream()
                    .filter(vm -> vm.getCpuPercentUtilization() < UNDERLOAD_THRESHOLD)
                    .collect(Collectors.toList());

            System.out.printf(
                "[Monitor t=%.1fs] LB=%.3f > threshold. Overloaded=%d Underloaded=%d%n",
                simTime, lastLB, overloaded.size(), underloaded.size()
            );

            if (!overloaded.isEmpty() && !underloaded.isEmpty()) {
                Vm target = underloaded.stream()
                        .min(Comparator.comparingDouble(Vm::getCpuPercentUtilization))
                        .orElse(null);
                if (target != null) {
                    System.out.printf(
                        "[Monitor t=%.1fs] Recommended target: VM %d (util=%.2f)%n",
                        simTime, target.getId(), target.getCpuPercentUtilization()
                    );
                }
            }
        }
    }

    /**
     * Load imbalance degree. (Equation 3.3)
     * LB = (max(ui) - min(ui)) / avg(ui)
     */
    public double computeLoadImbalance(List<Vm> vms) {
        DoubleSummaryStatistics stats = vms.stream()
                .mapToDouble(Vm::getCpuPercentUtilization)
                .summaryStatistics();
        double avg = stats.getAverage();
        if (avg == 0) return 0.0;
        return (stats.getMax() - stats.getMin()) / avg;
    }

    /** Average CPU utilisation recorded during the simulation. */
    public double getAvgUtilisationPct() {
        if (utilSnapshots == 0) return 0.0;
        return (utilSum / utilSnapshots) * 100.0;
    }

    public double getLastLB()      { return lastLB; }
    public int    getCheckCount()  { return checkCount; }
    public int    getReallocCount(){ return reallocCount; }
}

package com.soear;

/**
 * SimulationResult
 *
 * Holds the five performance metrics for one algorithm run.
 * Used to compare SOEAR, Round-Robin, and FFD.
 */
public class SimulationResult {

    private final String algorithmName;
    private final double totalEnergyJoules;
    private final double avgCpuUtilisationPct;
    private final double makespanSeconds;
    private final double throughputTasksPerSec;
    private final double loadImbalanceDegree;
    private final int    cloudletsCompleted;

    public SimulationResult(
            String algorithmName,
            double totalEnergyJoules,
            double avgCpuUtilisationPct,
            double makespanSeconds,
            double throughputTasksPerSec,
            double loadImbalanceDegree,
            int    cloudletsCompleted) {

        this.algorithmName         = algorithmName;
        this.totalEnergyJoules     = totalEnergyJoules;
        this.avgCpuUtilisationPct  = avgCpuUtilisationPct;
        this.makespanSeconds       = makespanSeconds;
        this.throughputTasksPerSec = throughputTasksPerSec;
        this.loadImbalanceDegree   = loadImbalanceDegree;
        this.cloudletsCompleted    = cloudletsCompleted;
    }

    public String getAlgorithmName()         { return algorithmName; }
    public double getTotalEnergyJoules()     { return totalEnergyJoules; }
    public double getAvgCpuUtilisationPct()  { return avgCpuUtilisationPct; }
    public double getMakespanSeconds()       { return makespanSeconds; }
    public double getThroughputTasksPerSec() { return throughputTasksPerSec; }
    public double getLoadImbalanceDegree()   { return loadImbalanceDegree; }
    public int    getCloudletsCompleted()    { return cloudletsCompleted; }
}

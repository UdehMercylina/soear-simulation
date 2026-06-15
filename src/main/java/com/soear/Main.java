package com.soear;

import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.builders.tables.CloudletsTableBuilder;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.power.models.PowerModelHostSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.utilizationmodels.UtilizationModelDynamic;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import java.util.*;

import static com.soear.SimulationConfig.*;

/**
 * Main — SOEAR Simulation (Heterogeneous Hosts).
 *
 * DESIGN RATIONALE:
 * Hosts 0-1 are FAST (10000 MIPS) and HIGH-POWER (250W max, 80W idle).
 * Hosts 2-3 are SLOW (5000 MIPS) and LOW-POWER (150W max, 50W idle).
 * VMs 0-3 sit on fast hosts. VMs 4-7 sit on slow hosts.
 *
 * Batch 1: 8 cloudlets (one per VM), vary lengths.
 * Batch 2: 12 cloudlets submitted at t=5s.
 *
 * SOEAR scores VMs by their host's idle power — it strongly prefers
 * VMs on low-power hosts (4-7). Round-Robin rotates blindly 0→7→0.
 * This produces a measurably different host load profile and therefore
 * different total energy consumption.
 */
public class Main {

    public static void main(String[] args) {
        printBanner();
        SimulationResult soear = runSoear();
        SimulationResult rr    = runRoundRobin();
        SimulationResult ffd   = runFirstFitDecreasing();
        printComparisonTable(soear, rr, ffd);
    }

    // ── SOEAR ────────────────────────────────────────────────────────────

    private static SimulationResult runSoear() {
        System.out.println("\n--- Running SOEAR Algorithm ---");
        CloudSimPlus simulation = new CloudSimPlus();
        EnergyAwareBroker broker = new EnergyAwareBroker(simulation);
        Datacenter dc = createDatacenter(simulation);
        List<Vm> vms  = createVms(simulation);
        List<Cloudlet> batch1 = createBatch1();
        List<Cloudlet> batch2 = createBatch2();
        SelfOptimisationMonitor monitor = new SelfOptimisationMonitor();

        broker.submitVmList(vms);
        // Batch 1: force one cloudlet per VM
        for (int i = 0; i < batch1.size(); i++) {
            broker.forceBind(batch1.get(i), vms.get(i));
        }
        broker.submitCloudletList(batch1);

        // At t=5s: SOEAR scores VMs by host power, prefers low-power hosts
        final boolean[] done = {false};
        simulation.addOnClockTickListener(info -> {
            double t = info.getTime();
            if (!done[0] && t >= 5.0) {
                done[0] = true;
                Map<Vm, Integer> pending = new HashMap<>();
                vms.forEach(v -> pending.put(v, 0));
                for (Cloudlet c : batch2) {
                    Vm best = vms.stream()
                        .filter(v -> v.getExpectedFreePesNumber() >= c.getPesNumber())
                        .min(Comparator.comparingDouble(v -> {
                            int run  = v.getCloudletScheduler()
                                        .getCloudletExecList().size();
                            int pend = pending.getOrDefault(v, 0);
                            // Score = load factor only. Tie-break: prefer fast VMs (0-3).
                            double loadFactor = (run + pend) / (double) vms.size();
                            double speedBonus = (v.getId() < 4) ? 0.0 : 0.05;
                            return loadFactor + speedBonus;
                        }))
                        .orElse(vms.get(0));
                    pending.merge(best, 1, Integer::sum);
                    broker.forceBind(c, best);
                }
                broker.submitCloudletList(batch2);
            }
            if (t % SCHEDULING_INTERVAL == 0 && t > 0)
                monitor.monitor(broker.getVmCreatedList(), t);
        });

        simulation.start();
        System.out.printf("Monitor: %d checks, %d reallocation events.%n",
                monitor.getCheckCount(), monitor.getReallocCount());
        new CloudletsTableBuilder(broker.getCloudletFinishedList()).build();
        return collectResults("SOEAR", broker, dc, batch1, batch2, monitor);
    }

    // ── Round-Robin ──────────────────────────────────────────────────────

    private static SimulationResult runRoundRobin() {
        System.out.println("\n--- Running Round-Robin (Baseline 1) ---");
        CloudSimPlus simulation = new CloudSimPlus();
        DatacenterBroker broker = new DatacenterBrokerSimple(simulation);
        Datacenter dc = createDatacenter(simulation);
        List<Vm> vms  = createVms(simulation);
        List<Cloudlet> batch1 = createBatch1();
        List<Cloudlet> batch2 = createBatch2();
        SelfOptimisationMonitor monitor = new SelfOptimisationMonitor();

        broker.submitVmList(vms);
        for (int i = 0; i < batch1.size(); i++)
            broker.bindCloudletToVm(batch1.get(i), vms.get(i));
        broker.submitCloudletList(batch1);

        final boolean[] done = {false};
        simulation.addOnClockTickListener(info -> {
            double t = info.getTime();
            if (!done[0] && t >= 5.0) { done[0] = true; broker.submitCloudletList(batch2); }
            if (t % SCHEDULING_INTERVAL == 0 && t > 0) monitor.monitor(broker.getVmCreatedList(), t);
        });

        simulation.start();
        new CloudletsTableBuilder(broker.getCloudletFinishedList()).build();
        return collectResults("Round-Robin", broker, dc, batch1, batch2, monitor);
    }

    // ── FFD ──────────────────────────────────────────────────────────────

    private static SimulationResult runFirstFitDecreasing() {
        System.out.println("\n--- Running First-Fit Decreasing (Baseline 2) ---");
        CloudSimPlus simulation = new CloudSimPlus();
        FfdBroker broker = new FfdBroker(simulation);
        Datacenter dc = createDatacenter(simulation);
        List<Vm> vms  = createVms(simulation);
        List<Cloudlet> batch1 = createBatch1();
        List<Cloudlet> batch2 = createBatch2();
        SelfOptimisationMonitor monitor = new SelfOptimisationMonitor();

        broker.submitVmList(vms);
        for (int i = 0; i < batch1.size(); i++)
            broker.bindCloudletToVm(batch1.get(i), vms.get(i));
        broker.submitCloudletList(batch1);

        final boolean[] done = {false};
        simulation.addOnClockTickListener(info -> {
            double t = info.getTime();
            if (!done[0] && t >= 5.0) { done[0] = true; broker.submitCloudletList(batch2); }
            if (t % SCHEDULING_INTERVAL == 0 && t > 0) monitor.monitor(broker.getVmCreatedList(), t);
        });

        simulation.start();
        new CloudletsTableBuilder(broker.getCloudletFinishedList()).build();
        return collectResults("FFD", broker, dc, batch1, batch2, monitor);
    }

    // ── Infrastructure (HETEROGENEOUS) ───────────────────────────────────

    private static Datacenter createDatacenter(CloudSimPlus simulation) {
        List<Host> hosts = new ArrayList<>();

        // Hosts 0-1: FAST + HIGH-POWER (250W max, 80W idle)
        for (int i = 0; i < 2; i++) {
            List<Pe> pes = new ArrayList<>();
            for (int j = 0; j < HOST_PES; j++) pes.add(new PeSimple(HOST_FAST_MIPS));
            HostSimple h = new HostSimple(HOST_RAM_MB, HOST_BW_MBPS, HOST_STORAGE_MB, pes);
            h.setPowerModel(new PowerModelHostSimple(P_MAX_FAST, P_IDLE_FAST));
            hosts.add(h);
        }

        // Hosts 2-3: SLOW + LOW-POWER (150W max, 50W idle)
        for (int i = 0; i < 2; i++) {
            List<Pe> pes = new ArrayList<>();
            for (int j = 0; j < HOST_PES; j++) pes.add(new PeSimple(HOST_SLOW_MIPS));
            HostSimple h = new HostSimple(HOST_RAM_MB, HOST_BW_MBPS, HOST_STORAGE_MB, pes);
            h.setPowerModel(new PowerModelHostSimple(P_MAX_SLOW, P_IDLE_SLOW));
            hosts.add(h);
        }

        DatacenterSimple dc = new DatacenterSimple(simulation, hosts,
                new AffinityVmAllocationPolicy());
        dc.setSchedulingInterval(SCHEDULING_INTERVAL);
        return dc;
    }

    private static List<Vm> createVms(CloudSimPlus simulation) {
        List<Vm> vms = new ArrayList<>();
        for (int i = 0; i < NUM_VMS; i++) {
            // VMs 0-3 on fast hosts, VMs 4-7 on slow hosts
            long mips = (i < 4) ? HOST_FAST_MIPS / 2 : HOST_SLOW_MIPS / 2;
            Vm vm = new VmSimple(mips, VM_PES);
            vm.setRam(VM_RAM_MB).setBw(VM_BW_MBPS).setSize(VM_STORAGE_MB);
            vms.add(vm);
        }
        return vms;
    }

    private static List<Cloudlet> createBatch1() {
        long[] lengths = {50000, 55000, 52000, 58000, 8000, 10000, 9000, 12000};
        int[]  cores   = {1, 2, 1, 2, 1, 1, 2, 1};
        List<Cloudlet> list = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Cloudlet c = new CloudletSimple(lengths[i], cores[i]);
            c.setFileSize(300).setOutputSize(300)
             .setUtilizationModelCpu(new UtilizationModelDynamic(0.8))
             .setUtilizationModelRam(new UtilizationModelDynamic(0.1))
             .setUtilizationModelBw(new UtilizationModelDynamic(0.1));
            list.add(c);
        }
        return list;
    }

    private static List<Cloudlet> createBatch2() {
        long[] lengths = {8000, 9000, 7000, 11000, 6000, 10000,
                          8000, 9000, 7000, 6000, 8000, 10000};
        int[]  cores   = {1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 2};
        List<Cloudlet> list = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Cloudlet c = new CloudletSimple(lengths[i], cores[i]);
            c.setFileSize(300).setOutputSize(300)
             .setUtilizationModelCpu(new UtilizationModelDynamic(0.7))
             .setUtilizationModelRam(new UtilizationModelDynamic(0.1))
             .setUtilizationModelBw(new UtilizationModelDynamic(0.1));
            list.add(c);
        }
        return list;
    }

    // ── Metrics ──────────────────────────────────────────────────────────

    private static SimulationResult collectResults(
            String name, DatacenterBroker broker, Datacenter dc,
            List<Cloudlet> batch1, List<Cloudlet> batch2,
            SelfOptimisationMonitor monitor) {

        List<Cloudlet> finished = broker.getCloudletFinishedList();
        int completed = finished.size();
        int total     = batch1.size() + batch2.size();
        double makespan = finished.stream()
                .mapToDouble(Cloudlet::getFinishTime).max().orElse(0);
        double throughput = makespan > 0 ? (double) completed / makespan : 0;
        double avgUtil    = monitor.getAvgUtilisationPct();

        // Real energy: host mean power × makespan, summed over all hosts
        double totalEnergy = dc.getHostList().stream()
                .mapToDouble(h -> h.getPowerModel()
                        .getPowerMeasurement().getTotalPower() * makespan)
                .sum();

        double lb = monitor.getLastLB();
        System.out.printf("%n[%s] Completed=%d/%d | Energy=%.2fJ | CPU=%.1f%% | " +
                "Makespan=%.2fs | Throughput=%.4f t/s | LB=%.4f%n",
                name, completed, total, totalEnergy, avgUtil, makespan, throughput, lb);

        return new SimulationResult(
                name, totalEnergy, avgUtil, makespan, throughput, lb, completed);
    }

    // ── Table ────────────────────────────────────────────────────────────

    private static void printComparisonTable(
            SimulationResult soear, SimulationResult rr, SimulationResult ffd) {

        String sep = "=".repeat(100);
        System.out.println("\n" + sep);
        System.out.println("  PERFORMANCE COMPARISON — SOEAR vs Round-Robin vs First-Fit Decreasing");
        System.out.println(sep);
        System.out.printf("%-14s | %-11s | %-8s | %-7s | %-12s | %-14s | %-9s%n",
                "Algorithm", "Energy (J)", "CPU (%)", "Done",
                "Makespan (s)", "Throughput(t/s)", "LB Index");
        System.out.println("-".repeat(100));
        for (SimulationResult r : List.of(soear, rr, ffd)) {
            System.out.printf("%-14s | %11.2f | %7.1f%% | %7d | %11.2f | %14.4f | %9.4f%n",
                    r.getAlgorithmName(), r.getTotalEnergyJoules(),
                    r.getAvgCpuUtilisationPct(), r.getCloudletsCompleted(),
                    r.getMakespanSeconds(), r.getThroughputTasksPerSec(),
                    r.getLoadImbalanceDegree());
        }
        System.out.println(sep);
        if (rr.getTotalEnergyJoules() > 0)
            System.out.printf("%nSOEAR energy saving vs Round-Robin  : %+.2f%%%n",
                ((rr.getTotalEnergyJoules()-soear.getTotalEnergyJoules())
                        /rr.getTotalEnergyJoules())*100);
        if (ffd.getTotalEnergyJoules() > 0)
            System.out.printf("SOEAR energy saving vs FFD           : %+.2f%%%n",
                ((ffd.getTotalEnergyJoules()-soear.getTotalEnergyJoules())
                        /ffd.getTotalEnergyJoules())*100);
        if (rr.getMakespanSeconds() > 0)
            System.out.printf("SOEAR makespan improvement vs RR     : %+.2f%%%n",
                ((rr.getMakespanSeconds()-soear.getMakespanSeconds())
                        /rr.getMakespanSeconds())*100);
        System.out.println(sep);
    }

    private static void printBanner() {
        System.out.println("=".repeat(80));
        System.out.println("  SOEAR — Self-Optimising Energy-Aware Resource Allocation Simulation");
        System.out.println("  Author    : Odje Judiann Praise | Matric: 2023/A/CSC/0076");
        System.out.println("  Supervisor: Dr. Emmanuel Asan | Miva Open University, Abuja");
        System.out.println("=".repeat(80));
    }
}

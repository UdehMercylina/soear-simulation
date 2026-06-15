package com.soear;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.vms.Vm;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * EnergyAwareBroker — SOEAR algorithm.
 *
 * Scores VMs using the power model of their HOST.
 * Low-power hosts (2-3) get lower scores → SOEAR prefers them.
 * This produces measurably different energy vs Round-Robin which
 * assigns to hosts blindly regardless of power profile.
 */
public class EnergyAwareBroker extends DatacenterBrokerSimple {

    public static final double ALPHA  = 0.6;
    public static final double BETA   = 0.4;
    // Use slow-host constants as the reference power model
    public static final double P_IDLE = SimulationConfig.P_IDLE_SLOW;
    public static final double P_MAX  = SimulationConfig.P_MAX_SLOW;

    private final Map<Cloudlet, Vm> forcedBindings = new IdentityHashMap<>();

    public EnergyAwareBroker(CloudSimPlus simulation) {
        super(simulation);
    }

    public void forceBind(Cloudlet cloudlet, Vm vm) {
        forcedBindings.put(cloudlet, vm);
    }

    @Override
    protected Vm defaultVmMapper(Cloudlet cloudlet) {
        Vm forced = forcedBindings.get(cloudlet);
        if (forced != null) return forced;

        List<Vm> vms = getVmCreatedList();
        if (vms.isEmpty()) return Vm.NULL;

        return vms.stream()
                .filter(vm -> vm.getExpectedFreePesNumber() >= cloudlet.getPesNumber())
                .min(Comparator.comparingDouble(this::score))
                .orElse(Vm.NULL);
    }

    /**
     * SOEAR scoring: uses the host's actual idle power to prefer
     * energy-efficient (low-power) hosts. Lower score = preferred.
     * (Equation 3.4)
     */
    private double score(Vm vm) {
        double util      = vm.getCpuPercentUtilization();
        double hostIdle  = vm.getHost().getPowerModel().getStartupPower();
        double hostMax   = vm.getHost().getPowerModel().getShutDownPower();
        double power     = hostIdle + (hostMax - hostIdle) * util;
        return (ALPHA * util) + (BETA * power);
    }

    /** Reference linear power model for energy calculation. */
    public static double estimatePower(double u) {
        return P_IDLE + (P_MAX - P_IDLE) * u;
    }
}

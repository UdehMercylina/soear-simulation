package com.soear;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.vms.Vm;

import java.util.Comparator;
import java.util.List;

/**
 * FfdBroker — First-Fit Decreasing baseline.
 *
 * Assigns each cloudlet to the VM with the most free PEs that still
 * has enough capacity to run it — no energy consideration at all.
 * This is Baseline 2 in the performance evaluation.
 */
public class FfdBroker extends DatacenterBrokerSimple {

    public FfdBroker(CloudSimPlus simulation) {
        super(simulation);
    }

    @Override
    protected Vm defaultVmMapper(Cloudlet cloudlet) {
        List<Vm> vms = getVmCreatedList();
        if (vms.isEmpty()) return Vm.NULL;

        // First-Fit Decreasing: pick the VM with the most free PEs
        // that can still accommodate the cloudlet
        return vms.stream()
                .filter(vm -> vm.getExpectedFreePesNumber() >= cloudlet.getPesNumber())
                .max(Comparator.comparingLong(Vm::getExpectedFreePesNumber))
                .orElse(Vm.NULL);
    }
}

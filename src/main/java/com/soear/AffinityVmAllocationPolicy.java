package com.soear;

import org.cloudsimplus.allocationpolicies.VmAllocationPolicyAbstract;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.vms.Vm;

import java.util.List;
import java.util.Optional;

/**
 * AffinityVmAllocationPolicy — pins VMs to specific hosts.
 *
 * VMs 0-3 → Hosts 0-1 (fast, high-power: 250W max, 80W idle)
 * VMs 4-7 → Hosts 2-3 (slow, low-power: 150W max, 50W idle)
 *
 * This guarantees that SOEAR's host-power-aware scoring actually
 * maps to different physical power profiles at runtime.
 */
public class AffinityVmAllocationPolicy extends VmAllocationPolicyAbstract {

    @Override
    protected Optional<Host> defaultFindHostForVm(Vm vm) {
        List<Host> hosts = getHostList();
        long vmId = vm.getId();

        // VMs 0-3 → fast hosts (index 0-1), VMs 4-7 → slow hosts (index 2-3)
        int hostIndex;
        if (vmId < 4) {
            hostIndex = (int)(vmId % 2);         // 0→0, 1→1, 2→0, 3→1
        } else {
            hostIndex = (int)(2 + (vmId - 4) % 2); // 4→2, 5→3, 6→2, 7→3
        }

        if (hostIndex < hosts.size()) {
            Host target = hosts.get(hostIndex);
            if (target.isSuitableForVm(vm)) {
                return Optional.of(target);
            }
        }

        // fallback: first suitable host
        return hosts.stream().filter(h -> h.isSuitableForVm(vm)).findFirst();
    }
}

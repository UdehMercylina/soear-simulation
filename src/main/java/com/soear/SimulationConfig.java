package com.soear;

/**
 * SimulationConfig — Central configuration for the SOEAR simulation.
 *
 * Hosts are heterogeneous: two high-power fast hosts and two
 * low-power slow hosts. SOEAR prefers low-power hosts when load
 * permits, producing measurably lower energy than Round-Robin.
 */
public class SimulationConfig {

    // Datacenter
    public static final int    NUM_HOSTS      = 4;
    public static final int    HOST_PES       = 8;
    public static final long   HOST_RAM_MB    = 32768;
    public static final long   HOST_BW_MBPS   = 10000;
    public static final long   HOST_STORAGE_MB = 1_000_000;

    // Host types (2 fast high-power, 2 slow low-power)
    // Hosts 0-1: fast, 250W max, 80W idle — high-performance
    // Hosts 2-3: slow, 150W max, 50W idle — energy-efficient
    public static final long   HOST_FAST_MIPS = 10000;
    public static final long   HOST_SLOW_MIPS = 5000;
    public static final double P_MAX_FAST     = 250.0;
    public static final double P_IDLE_FAST    = 80.0;
    public static final double P_MAX_SLOW     = 150.0;
    public static final double P_IDLE_SLOW    = 50.0;

    // VMs — 2 per host
    public static final int    NUM_VMS        = 8;
    public static final int    VM_PES         = 4;
    public static final long   VM_MIPS        = 2000;
    public static final long   VM_RAM_MB      = 4096;
    public static final long   VM_BW_MBPS     = 1000;
    public static final long   VM_STORAGE_MB  = 10000;

    // Cloudlets
    public static final int    NUM_CLOUDLETS  = 20;
    public static final long   CLOUDLET_MIN_MI = 2000;
    public static final long   CLOUDLET_MAX_MI = 20000;
    public static final int    CLOUDLET_MIN_PES = 1;
    public static final int    CLOUDLET_MAX_PES = 2;
    public static final long   CLOUDLET_FILE_SIZE  = 300;
    public static final long   CLOUDLET_OUT_SIZE   = 300;

    // Scheduling
    public static final double SCHEDULING_INTERVAL = 1.0;
    public static final long   RANDOM_SEED        = 42;

    // Legacy power constants (used in EnergyAwareBroker scoring)
    public static final double P_IDLE_WATTS   = P_IDLE_SLOW;
    public static final double P_MAX_WATTS    = P_MAX_SLOW;
}

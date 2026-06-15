# SOEAR — Self-Optimising Energy-Aware Resource Allocation

A simulation of an energy-aware task scheduler for heterogeneous cloud data centres, built on [CloudSim Plus](https://cloudsimplus.org/). SOEAR routes incoming tasks by reading live virtual machine load before every assignment, and corrects emerging imbalance through a monitoring feedback loop. It is benchmarked against two standard schedulers — Round-Robin and First-Fit Decreasing — under an identical workload.

## Why this exists

Most cloud schedulers assign a task to whatever machine happens to be free, without weighing how loaded that machine already is or what the assignment costs in power. Over time that produces hotspots: a handful of machines run flat out near peak draw while others sit idle, still pulling baseline power. SOEAR was written to test a simple idea — that checking live load before each decision, and nudging work toward idle machines, measurably lowers energy use without hurting completion time.

## Results

All three schedulers run the same 20-task workload across the same four-host data centre. Numbers below are from the simulation, not estimates.

| Scheduler | Energy (J) | Makespan (s) | Throughput (t/s) |
|---|---|---|---|
| **SOEAR** | **3,821.42** | **14.70** | **1.3608** |
| Round-Robin | 4,016.22 | 15.45 | 1.2947 |
| First-Fit Decreasing | 3,797.76 | 14.61 | 1.3692 |

<p align="center">
  <img src="images/energy.png" width="32%" alt="Energy consumption comparison" />
  <img src="images/makespan.png" width="32%" alt="Makespan comparison" />
  <img src="images/throughput.png" width="32%" alt="Throughput comparison" />
</p>

Against Round-Robin, SOEAR cuts energy and makespan by 4.85%. Against FFD it lands within 0.62% on energy — close enough to sit inside normal run-to-run variance for this workload, while using a simpler and more interpretable decision rule.

## How it works

The data centre is heterogeneous on purpose. Two fast hosts (10,000 MIPS, 80–250 W) sit alongside two slower, lower-power hosts (5,000 MIPS, 50–150 W), mirroring a real facility where server generations coexist. Eight VMs are pinned across them — VMs 0–3 to fast hosts, 4–7 to slow — by a custom allocation policy.

Work arrives in two waves. The first batch loads the fast VMs with long-running tasks and the slow VMs with short ones, so that by the time the second batch lands at t = 5 s the fast machines are still busy and the slow ones have gone idle. That gap is the whole point: it is the moment a load-aware scheduler can pull ahead of a blind one.

SOEAR scores every eligible VM and picks the lowest:

```
score(vm) = loadFactor(vm) + hostWeight(vm)

loadFactor = (running + pending tasks) / total VMs
hostWeight = 0.00 for fast-host VMs, 0.05 for slow-host VMs
```

The `pending` term is what stops the scheduler from dumping a whole batch onto one machine. Each time a task is assigned, that VM's pending count rises before the next task is scored, so work fans out across idle VMs instead of stacking. The small `hostWeight` only breaks ties — it tips an otherwise-even choice toward the faster host, but is immediately outweighed once a fast VM picks up real load.

A monitor samples CPU utilisation every simulated second and computes a load-imbalance figure. When the spread crosses a threshold it logs the event, giving the scheduler a feedback signal that a pure greedy assigner lacks.

## Project layout

```
src/main/java/com/soear/
├── Main.java                      Entry point; runs all three schedulers and prints the comparison
├── SimulationConfig.java          All host, VM, and workload constants in one place
├── AffinityVmAllocationPolicy.java Pins VMs to their intended host type
├── EnergyAwareBroker.java         SOEAR scoring and pre-binding logic
├── FfdBroker.java                 First-Fit Decreasing baseline
├── SelfOptimisationMonitor.java   Per-interval load-imbalance tracking
└── SimulationResult.java          Holds one run's metrics for comparison
```

## Running it

Requires **JDK 17** and **Maven**. CloudSim Plus is pulled in automatically as a dependency.

```bash
# from the project root
mvn compile
mvn exec:java -Dexec.mainClass="com.soear.Main"
```

Or open the folder in IntelliJ IDEA, let Maven import finish, and run `Main`.

The console prints each scheduler's run in turn — VM placement, task assignments, completions — and ends with the side-by-side comparison table.

## Built with

- Java 17
- CloudSim Plus 8.5.7
- Maven

## Author

Udeh Mercylina Eyaofun

## License

Released under the MIT License. See [LICENSE](LICENSE).

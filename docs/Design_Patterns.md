# SmartHome Design Patterns

This project implements the **seven distinct GoF patterns** below. Each one is used by a real
workflow in `Main` and/or the Swing dashboard; none is an unused example.

The required categories are covered:

- **Creational:** Factory Method
- **Structural:** Adapter, Composite
- **Behavioral:** Strategy, Observer, Command, Chain of Responsibility

`House` also acts as a Facade-like integration point, but it is **not counted** toward the seven
required patterns; the seven rows below are the audited set.

## Pattern matrix

| Pattern | Category | Design problem | Participating classes | Usage scenario | Benefit / trade-off |
|---|---|---|---|---|---|
| **Factory Method** | Creational | Creating many device families without hard-coding every `new` call in one branching method | `DeviceCreator` (creator), `HueLightCreator`, `NestThermostatCreator`, `GenericLightCreator`, `GenericThermostatCreator`, `GenericPlugCreator`, `MotionSensorCreator`, `DeviceFactory` (client) | `DeviceFactory.createDevice("LIGHT", "HUE", ...)` asks the registered Hue creator to build the device. `registerCreator(...)` adds a new family without editing the factory logic. | Open for new vendors/devices. Trade-off: one small creator class per family and a registry key to maintain. |
| **Adapter** | Structural | Vendor APIs use different method names (`switchPower`, `adjustDimmer`, `setTargetCelsius`) than the domain model | `PhilipsHueLightAPI`, `NestThermostatAPI` (adaptees); `HueLightAdapter`, `NestThermostatAdapter` (adapters); `LightDevice`, `ThermostatDevice` (targets) | A Hue bulb created by the factory behaves like a `LightDevice`; a Nest thermostat behaves like a `ThermostatDevice`, including energy-policy support. | Vendor code stays isolated. Trade-off: adapter must forward each setting carefully. |
| **Composite** | Structural | Treat a single device, a room, a floor, a nested group and the whole house uniformly for power/group actions | `Controllable`, `SmartDevice`, `DeviceGroup`, `Room`, `Floor`, `House` | `House.controlRoom(...)` calls `Room.turnOnAllDevices()`. `House.controlGroup(...)` flattens a registered group tree (a child group of devices is included), checks every device's permission first, then applies the action atomically. `House.getAllDevices()` de-duplicates the same tree used by energy reports. | Nested groups need no special-case code. Trade-off: recursive traversal must avoid duplicate children (handled by ID checks and by registering every nested group). |
| **Strategy** | Behavioral | Switch between Comfort, Eco and Away consumption rules without rewriting `House` | `EnergyPolicy`, `BaselinePolicy`, `ComfortPolicy`, `EcoPolicy`, `AwayPolicy`, `House`, `EnergyReport` | `house.applyEnergyPolicy(new EcoPolicy())` changes real device state; `house.compareEnergyPolicies(...)` estimates all strategies against `BaselinePolicy` without mutation. | Policies are interchangeable and testable. Trade-off: a policy must keep `apply` (mutating) and `estimateKwh` (read-only) clearly separate. |
| **Observer** | Behavioral | Let automation react to live sensor updates without the sensor knowing the rules | `Subject`, `Observer`, `SensorDevice`, `AutomationEngine`, `AutomationEvent` | `sensor.addObserver(engine)` then `sensor.updateReading(1.0)` publishes an event; the engine evaluates enabled rules and executes their commands. | Sensor and automation are decoupled. Trade-off: subscriptions must be managed once (duplicate observers are rejected). |
| **Command** | Behavioral | Store an action so scenes and rules can execute it later, with undo-like invoker separation | `Command`, `TurnDeviceOnCommand`, `TurnDeviceOffCommand`, `SetLightBrightnessCommand`, `SetThermostatTargetCommand`, `ApplyEnergyPolicyCommand`, `RaiseAlertCommand`, `Scene`, `AutomationRule` | The Good Night and Away scenes each store three commands; event/schedule rules store one command each. All setting commands call `House` so guest permissions still apply. | Requests become reusable objects. Trade-off: each action needs a small command class. |
| **Chain of Responsibility** | Behavioral | Classify alerts and route warnings by urgency without a giant `if/else` in `House` | `Alert`, `AlertSeverity`, `AlertHandler`, `InfoAlertHandler`, `WarningAlertHandler`, `CriticalAlertHandler`, `AlertManager`, `AlertHistory`, `AlertRecord` | `house.raiseAlert(...)` enters `AlertManager`'s chain; INFO is logged, WARNING notifies, CRITICAL is escalated. The GUI Alerts tab raises real alerts through the same chain. | New severities can be inserted as handlers. Trade-off: an unhandled alert must be detected by comparing history size (`raiseAlert` returns `false`). |

## Runnable scenario evidence

Run the assertion-based console scenario first; it prints one `[PASS]` line per check and fails fast:

```powershell
$files = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName
javac -d out $files
java -ea -cp out Main
```

| Pattern | Where to see it running |
|---|---|
| Factory Method | `Main`, section **11. FACTORY + ADAPTER + COMPOSITE** — creator lookup, direct `creator.create(...)`, registry update, unsupported combination rejection. |
| Adapter | `Main`, section **11** — factory-created Hue/Nest devices turn on, respond to Eco/Away policies and calculate brightness/target-aware kWh. |
| Composite | `Main`, sections **3**, **4**, **11** and **14** — floors/rooms/devices flattening, group failure lists, nested `DeviceGroup` power, `Living Zone` with its child `Lighting Group`, and atomic guest denial. GUI **Overview** tab offers both groups. |
| Strategy | `Main`, sections **9** and **10** — real policy application and read-only baseline comparison. GUI **Energy** tab applies policies and refreshes savings reports. |
| Observer | `Main`, section **6** — `sensor.updateReading(1.0)` triggers a brightness command; disabled/enabled rules are proven. GUI **Automation** tab publishes sensor readings. |
| Command | `Main`, sections **6** and **14** — Good Night and Away scenes store and execute commands, automation rules execute the same command objects, including permission-checked brightness/target commands. |
| Chain of Responsibility | `Main`, section **6A** — INFO/WARNING/CRITICAL alerts are routed to three different handlers and `RaiseAlertCommand` uses the chain. GUI **Alerts** tab raises alerts manually. |

## GUI workflow

```powershell
java -cp out GUI.SmartHomeApp
```

The dashboard tabs map to the PDF modules:

- Sign-in dialog chooses an account and checks its password; **Create account** adds a real member/guest/admin account. Sidebar **Switch user** re-authenticates so guest limits can be exercised interactively.
- **Overview** — household metrics, room-wide actions, nested-group ON/OFF (`Living Zone` and its child `Lighting Group`), and both Good Night and Away scenes.
- **Devices & rooms** — device table with connection/fault/status/live watts and a **Reading/Temp** column (thermostat current/target temperature, sensor reading + unit, light brightness). Permission-aware On/Off, brightness and thermostat controls, plus a factory-backed device registration form.
- **Automation** — enable/disable rules, configure a new threshold rule, add a daily schedule rule, publish sensor readings, run schedule checks, read-only history.
- **Alerts** — severity, source, value, message, routing table and explicit history clear.
- **Energy** — apply Comfort/Eco/Away, compare 24h reports against the independent baseline.
- **Household** — add members, change roles, transfer ownership, grant/revoke guest room/device access.
- Sidebar **Save state / Load state / Reset demo** use `PersistenceManager` and `DemoData`; loaded state restores the owner as the active account and all scenes/groups.

## UML evidence

- Source: [`uml-diagram.mmd`](uml-diagram.mmd)
- Rendered SVG (scalable): [`uml-diagram.svg`](uml-diagram.svg)
- Rendered PNG: [`uml-diagram.png`](uml-diagram.png)

The diagram marks interfaces, abstract classes, inheritance, realization, composition, aggregation
and dependency arrows. Pattern participants are grouped in labelled sections and cross-referenced
in the matrix above.

## Design notes

1. `EnergyPolicy.apply(...)` mutates real device state; `EnergyPolicy.estimateKwh(...)` is read-only.
   `compareEnergyPolicies(...)` only calls the read-only method, so device state and the active
   policy are unchanged by comparison.
2. `BaselinePolicy` is independent and named `"Normal Baseline"`; it is the fixed yardstick for
   every comparison and is not one of the three selectable saving strategies.
3. Guest access needs **both** an allowed room and an allowed device, and the device must actually
   belong to that room. Every command routes setting changes through `House` so guests cannot
   bypass permissions.
4. Domain classes never print. They return booleans/result objects or throw
   `IllegalArgumentException`; only `Main` and the GUI render messages.

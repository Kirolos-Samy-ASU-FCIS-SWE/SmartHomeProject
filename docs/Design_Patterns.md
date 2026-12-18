# Smart Home Design Patterns

This project implements **exactly seven** distinct, genuinely integrated GoF patterns. Each row below is exercised by `Main` and by the Swing dashboard; `House` is a thin facade and is not counted as an eighth pattern.

> Identifiers are UUID strings centralized in `IdGenerator`; no persistence layer is used, so IDs are stable only for the current run.

## Pattern matrix

| Pattern | Design problem | Participating classes | Usage scenario | Benefit / trade-off |
|---|---|---|---|---|
| **Factory Method** (creational) | Create several device families without a branching `new` block in the client | `DeviceCreator`, `LightCreator`, `ThermostatCreator`, `PlugCreator`, `SensorCreator`, `DeviceFactory` | `factory.create("LIGHT", Vendor.HUE, ...)` asks the registered creator to build the device; new families are added by `registerCreator(...)`. | Open for new device families. Trade-off: one small creator class and one registry key per family. |
| **Adapter** (structural) | Vendor APIs use different method names from the domain contract | `PhilipsHueLightAPI`, `HueLightAdapter`, `NestThermostatAPI`, `NestThermostatAdapter`, `LightDevice`, `ThermostatDevice` | The factory returns a Hue light that responds to normal `turnOn()` / `setBrightness()` and a Nest thermostat that responds to `setTargetTemperature()`. | Vendor code stays isolated. Trade-off: every vendor setting must be forwarded explicitly. |
| **Composite** (structural) | Treat devices, rooms, floors and nested groups uniformly for power and group actions | `Controllable`, `SmartDevice`, `DeviceGroup`, `Room`, `Floor`, `House` | The Overview tab controls `Living Zone`, a group containing the child `Lighting Group` plus a plug; failed leaf IDs are returned as UUID strings in `ControlResult`. | Nested groups need no special-case client code. Trade-off: recursive traversal must avoid duplicate children. |
| **Strategy** (behavioral) | Switch consumption rules without rewriting the house or energy service | `EnergyPolicy`, `ComfortPolicy`, `EcoPolicy`, `AwayPolicy`, `DeviceSettings`, `EnergyService`, `EnergyReport` | The Energy tab applies a policy (mutating) and compares 24-hour Comfort/Eco/Away estimates (read-only); Comfort is the documented baseline. | Policies are interchangeable and testable. Trade-off: `Vendor` is a fixed enum, because runtime vendor plugins are not required. |
| **Observer** (behavioral) | Let automation react to sensor readings without coupling the sensor to rules | `Subject`, `Observer`, `SensorDevice`, `AutomationEngine`, `AutomationRule` | The Automation tab publishes a reading; the engine receives `onUpdate(double)`, asks each rule to `matches(double)` and executes the stored command. | Sensor and rules are decoupled. Trade-off: duplicate observers are rejected and must be managed once. |
| **Command** (behavioral) | Store a request so scenes and rules can execute it later with permissions enforced | `Command`, `TurnDeviceOnCommand`, `TurnDeviceOffCommand`, `SetLightBrightnessCommand`, `SetThermostatTargetCommand`, `Scene`, `AutomationRule`, `DeviceController` | The Good Night scene and the daily schedule rule execute commands through `DeviceController`; a guest command fails because the controller checks UUID grants. | Requests become reusable invoker objects. Trade-off: one small class per action. |
| **Chain of Responsibility** (behavioral) | Route alerts by urgency without a large conditional in `House` | `AlertSeverity`, `AlertHandler`, `InfoAlertHandler`, `WarningAlertHandler`, `CriticalAlertHandler`, `AlertManager` | The Alerts tab raises INFO/WARNING/CRITICAL messages; the chain logs, notifies, or escalates to the owner. | New severities can be inserted as handlers. Trade-off: an unhandled severity returns an empty routing string. |

## Runnable scenario

```powershell
$files = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName
javac -Xlint:all -d out $files
if ($LASTEXITCODE -eq 0) { java -ea -cp out Main }
```

`Main` prints one `[PASS]` line per check and fails fast. Its nine sections cover UUID identity/accounts, roles/guest grants, Factory + Adapter, Composite + `ControlResult`, Scene + Command, Observer, daily schedule, energy reports, and the alert chain.

To launch the dashboard:

```powershell
java -cp out GUI.SmartHomeApp
```

## GUI modules

| PDF module | Tab |
|---|---|
| User registration, households and roles | **Household** |
| Device integration, catalog and status | **Devices** |
| Rooms, groups and scenes | **Overview** |
| Automation rules and schedules | **Automation** |
| Monitoring, alerts and escalation | **Alerts** |
| Energy policies and reporting | **Energy** |

All combo boxes store UUID strings and resolve objects through `HashMap<String, ...>` lookups. **Reset demo** rebuilds the run-scoped household; there are no Save/Load persistence controls.

## UML

- Source: [`uml-diagram.mmd`](uml-diagram.mmd)
- Rendered SVG: [`uml-diagram.svg`](uml-diagram.svg)
- Rendered PNG: [`uml-diagram.png`](uml-diagram.png)

The diagram marks all seven pattern participants and the major relationships, UUID fields and UUID-keyed lookup maps.

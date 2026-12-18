# Verification and gap closure

Last verified: **2026-12-18**

## Final commands and result

```powershell
$javac = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\javac.exe"
$java  = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe"
$files = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName

& $javac -Xlint:all -d out $files
& $java -ea -cp out Main
& $java -cp out GUI.SmartHomeApp
```

Observed result:

- `COMPILE_EXIT:0`
- **0 compiler warnings** with `-Xlint:all` (all serializable classes have a `serialVersionUID`,
  collection fields use serializable concrete types, GUI-only state is `transient`, and the few
  reviewed constructor `this` escapes are explicitly annotated with a justification).
- `All 221 checks passed.`
- `RUN_EXIT:0`
- GUI process stayed alive with **0 stderr lines** and **0 stdout errors** during the startup smoke test.
- `git add` / `git commit` print **no `LF will be replaced by CRLF` warnings** after adding `.gitattributes`
  (`* text=auto eol=lf`, with PNG kept binary). The repository normalizes to LF on every platform.
- `docs/uml-diagram.mmd` renders with **0 parse errors** in both Mermaid CLI v10.9.1 and v12.2.0.

`Main` is the single deep assertion-based user path. It fails immediately on any broken behavior,
so the passing count is the regression evidence for every item below.

## Previously identified gaps — all closed

| Gap | How it is closed | Evidence |
|---|---|---|
| Duplicate `User` / `UserRole` models | Canonical `User_Household.User`; old `User_Management.User` deleted. Password stored as salted PBKDF2 hash, never plain text. | `Main` sections 1, 12, 13. |
| Duplicate/dead Energy classes | Old `EnergyPolicyStrategy`, `EnergyManager`, `ComfortEnergyPolicy`, `EcoEnergyPolicy`, `AwayEnergyPolicy`, old `Scene` deleted. One `Energy_Management` set remains. | Clean compile over `src`. |
| NaN / Infinity validation | Finite checks in `SmartDevice`, `LightDevice`, `ThermostatDevice`, all energy policies, `EnergyReport`, `House` energy methods, `Alert`, `AutomationEvent`, `Schedule`. | `Main` checks named `NaN...`, `Infinite...`, `Bad schedule...`, `Non-finite alert...`. |
| Adapter/policy integration | `HueLightAdapter extends LightDevice`, `NestThermostatAdapter extends ThermostatDevice`; factory-created adapters react to Eco/Away and use brightness/target-aware kWh. | `Main` section 11. |
| `registerDeviceToRoom()` return bug | Returns the actual `Room.addDevice(...)` result and rejects duplicate device IDs across the house. | `Main` sections 3 and 12. |
| Room duplicate identity inconsistency | `Room`, `Floor`, `Vendor`, `DeviceGroup` and `House` all reject duplicate IDs by ID, not object reference. | `Main` sections 2, 3, 4. |
| Contributed automation files unsafe to merge | Adapted versions placed in `src/Automation_Management`; raw strings replaced by `RuleTriggerType`/`ConditionOperator`; root contributed files deleted. | `Main` section 6. |
| Automation package dependency inversion | `Observer`, `Subject`, `AutomationEvent` moved to neutral `Event_Management`; `Devices_Management` no longer depends on `Automation_Management`. | Clean compile and grep of imports. |
| Simple Factory not formal enough | Added real Factory Method layer: abstract `DeviceCreator`, six concrete creators, `DeviceFactory` registry/client. | `Main` section 11. |
| No alerts / no seventh pattern | Added `Alert_Management` with severity, read-only history and a real Chain of Responsibility (`Info`, `Warning`, `Critical` handlers). | `Main` section 6A; GUI Alerts tab. |
| Commands bypassed permissions | All on/off, brightness and target commands now call `House.controlDevice(...)`, `setLightBrightness(...)` or `setThermostatTarget(...)` with a user ID. | `Main` guest-denied checks and section 6. |
| Room/device mismatch loophole | After permission checks, `setLightBrightness` and `setThermostatTarget` resolve the device inside the permission-checked room, not globally. | `Main` check `Room/device mismatch denied`. |
| Domain classes printed messages | No `System.out` remains outside `Main`. Domain methods return `boolean`, `ControlResult` or throw `IllegalArgumentException`. | Grep: all `System.out` matches are in `src/Main.java`. |
| Room group actions inconsistent | `Room.turnOnAllDevices()` / `turnOffAllDevices()` return failed-device lists like `DeviceGroup.groupTurnOn/off()`. | `Main` section 4. |
| Validation style inconsistent | Rule: invalid required input throws `IllegalArgumentException`; ordinary business rejection returns `false`; predicates/queries return `false`/`null`. Applied across `House`, `Floor`, `Room`, `Vendor`, `User`, `DeviceGroup` and commands. | `Main` checks for null guest, blank IDs, duplicate add, invalid state. |
| Owner transfer missing | `House.transferOwnership(...)` added; `changeMemberRole(..., Role.Owner)` delegates to it. Previous owner becomes Admin. | `Main` roles section. |
| Multiple homes not proven | `User.createHome(...)` and `findHomeById(...)` tested; persistence round-trip also checks the home graph. | `Main` sections 1 and 12. |
| Fault/online status only local | `House.reportDeviceFault`, `clearDeviceFault`, `setDeviceOnline` enforce Owner/Admin and update device status. | `Main` section 4; GUI Devices tab. |
| Schedules were daily-only | `Schedule` now supports `DAILY`, `INTERVAL` and `ONCE`, plus duplicate-fire protection via `getDueKey(...)`. | `Main` section 6. |
| No persistence | `PersistenceManager` saves/loads the whole `User -> House` object graph. All runtime objects are serializable. | `Main` section 12. |
| No GUI | Swing dashboard `GUI.SmartHomeApp` with six tabs, permission-aware controls, automation, alerts, energy, household and save/load/reset. | GUI startup smoke test; `Main` section 13 checks demo data. |
| No UML / pattern matrix | `docs/uml-diagram.mmd`, `.svg`, `.png` and `docs/Design_Patterns.md` with the required pattern matrix and runnable scenarios. | Files present in `docs/`. |
| Login / account flow only implicit | GUI opens with a password-checked sign-in dialog, offers **Create account** that really adds a household member, and **Switch user** re-authenticates before changing the active user. | GUI startup smoke test; `Main` sections 1 and 14 (password checks). |
| Away scene not demonstrable | `DemoData` builds distinct Good Night and Away scenes; the GUI selector applies either; `Main` applies both and verifies light/plug state and thermostat targets. | `Main` section 14. |
| Live readings not visible in the GUI | Device table has a **Reading/Temp** column (thermostat current/target, sensor value + unit, light brightness, plug watts) and a live detail label for the selected device. | `Main` section 14 verifies the underlying readings; GUI smoke test renders the table. |
| Nested groups built but not controllable | `House.addGroup(...)` registers the whole group tree; `House.controlGroup(...)` checks every leaf's permission before changing any device; the GUI group selector exposes both the parent and child. | `Main` section 14 proves parent/child actions, flattening, power and atomic guest denial. |
| Device / rule / schedule creation only in code | GUI adds devices through `DeviceFactory` + `House.registerDeviceToRoom(...)`, configures threshold rules, adds daily schedule rules, and still supports enable/disable and schedule checks. | `Main` sections 13 and 14; GUI smoke test. |
| Compiler warnings from persistence model | `serialVersionUID` added to serializable classes, interface-typed collection fields changed to serializable concrete types, Swing-only state marked `transient`, and reviewed constructor escapes annotated with reasons. | `javac -Xlint:all` reports 0 warnings. |
| Git `LF will be replaced by CRLF` notices | Added `.gitattributes` with `* text=auto eol=lf` (and `*.png binary`, `*.svg text eol=lf`), so staging/committing no longer prints conversion warnings despite local `core.autocrlf=true`. | Clean `git add -A --dry-run` and clean commit output. |
| Mermaid parse error on annotated classes | Older Mermaid versions reject `class X <<annotation>> { ... }` and also reject an annotation split onto its own line before `{`. All 42 annotated classes now place `<<annotation>>` **inside** the braces, the form supported by v10 and v12. | `mmdc` v10.9.1 and v12.2.0 both exit 0; SVG/PNG regenerated from the corrected source. |

## PDF rubric self-check

| Rubric row | Coverage |
|---|---|
| Accounts, Households & Roles | Owner/Admin/Member/Guest, multiple homes, room+device guest limits, owner transfer. |
| Devices, Rooms & Group Actions | Four device kinds, vendor catalog, fault/connection status, nested Composite groups, scenes, room-wide `ControlResult`. |
| Scenes, Rules & Scheduling | Command-backed scenes, event rules with thresholds, daily/interval/once schedules, enable/disable, history. |
| Monitoring, Alerts & Status | Live sensor readings, Observer subscriptions, severity classification, urgency routing, alert history. |
| Energy Policies & Reports | Comfort/Eco/Away application, independent baseline, real and estimated kWh, savings reports, read-only comparison. |
| Seven GoF patterns | Factory Method, Adapter, Composite, Strategy, Observer, Command, Chain of Responsibility — all integrated, none unused. |
| Pattern documentation & UML evidence | Matrix, runnable scenario map, Mermaid source and rendered SVG/PNG. |
| GUI Design and Usability | Desktop dashboard with clear visual hierarchy, tabbed workflows, feedback labels, validated forms and persistent state. |

No item from the previously identified small or big gap list is intentionally left unimplemented.

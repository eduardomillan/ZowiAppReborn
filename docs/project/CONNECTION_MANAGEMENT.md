# Connection Management

This document describes the full Bluetooth connection lifecycle of the Android app,
ordered chronologically:

1. **App entry** — the Splash decides whether a robot is already registered or a new one
   must be paired (Wizard).
2. **Pairing a new robot** — discovery, connection and naming via the Wizard.
3. **Connecting to a previously registered robot** — automatic on screen resume and via
   the manual reconnect button.
4. **Disconnection & "Forget Zowi"** — tearing down the connection and clearing the
   stored robot.

The low-level connection itself is the same in every case: a Bluetooth Classic **SPP**
socket (`AndroidBtConnectionController`, UUID `00001101-0000-1000-8000-00805f9b34fb`,
`app/src/main/java/edu/millanet/zowi/adapters/AndroidBtConnectionController.kt:24`). Before the
connection the app makes sure the robot is **bonded** with the system
(`BTAdapterController.ensurePaired()`, see §2.2): it calls `createBond()` itself and answers
the PIN request automatically, so the user never types a PIN. Runtime permissions
(`BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` on Android 12+, location on 6-11) are requested by
`BaseActivity` (`utils/BluetoothPermissions.java`).

---

## 1. App entry — the Splash decision

`SplashPresenterImpl.onContinueClicked()`
(`app/src/main/java/edu/millanet/zowi/presenters/splash/SplashPresenterImpl.java:21`) computes:

```java
boolean isActiveSession =
    this.sessionController.loadActiveZowiDeviceAddress() != null
    || this.sessionController.hasDismissedWizard();
```

- If `isActiveSession` is **true** (a robot address is stored, or the wizard was
  previously dismissed), it navigates to `HomeViewActivity` — an interactive screen that
  tries to connect immediately (see §3).
- If **false** (no robot has ever been registered), it launches the **Wizard** to pair a
  new robot (see §2).

---

## 2. Pairing a new robot (Wizard flow)

The Wizard is driven by `WizardPresenterImpl`
(`app/src/main/java/edu/millanet/zowi/presenters/wizard/WizardPresenterImpl.java`) and
`WizardViewActivity`
(`app/src/main/java/edu/millanet/zowi/views/wizard/WizardViewActivity.java`). It is only used
when no robot is registered yet.

### 2.1 Discovery (`findZowis`)

`WizardPresenterImpl.findZowis()` (`:33`) delegates to
`FindZowisInteractorImpl.findZowis()`
(`zowi-core/src/main/kotlin/edu/millanet/zowi/usecases/FindZowisInteractorImpl.kt:12`), which:

1. Enables Bluetooth (`BTAdapterController.enableBluetooth()`).
2. Starts discovery (`BTAdapterController.startBTDiscovery()`) and adds the already bonded
   devices (`getBondedDevices()`).
3. Filters devices: a device is considered a Zowi if its **name starts with `"Zowi"`**
   (case-insensitive) or its **MAC address starts with `"B4:9D:0B:3"`**.
4. `findAllZowis()` collects **all** matches (distinct by address). After the first one it
   keeps listening for 4 s (`GRACE_SECONDS`) and then stops. The CLI still uses the
   single-result `findZowis()` (`firstOrError()`).

If exactly one Zowi is found the wizard goes straight to the pairing page; if there are
several, `WizardView.showSeveralZowisFound()` shows a list (one pink button per robot with
name and MAC) in the same page and the user picks one. The MAC is always shown on the
pairing page.

The discovery itself is implemented in `AndroidBtAdapterController.startBTDiscovery()`
(`app/src/main/java/edu/millanet/zowi/adapters/AndroidBtAdapterController.kt:38`) using a
`BroadcastReceiver` for `BluetoothDevice.ACTION_FOUND`. It completes only when
`BluetoothAdapter.ACTION_DISCOVERY_FINISHED` is received.

> **Timeout analysis:** there is **no application-level timeout** on discovery. The
> `Observable` has no `.timeout(...)` operator, so the only limit is Android's own BT
> discovery window (≈ 12 s by default at the OS level). When discovery finishes without a
> matching device, the `Observable` completes empty and `.firstOrError()` emits an error,
> which the presenter surfaces as `showNoZowisFound()`. Note that a *different* 3-second
> timeout does exist — but only for receiving robot data **after** a connection succeeds
> (see §2.2).

### 2.2 Connection & pairing (`connectToZowi`)

Once a device is found, `WizardPresenterImpl.connectToZowi(address)` (`:46`) calls
`ConnectToZowiInteractorImpl.connectToZowiAndRetrieveData(address)`
(`zowi-core/src/main/kotlin/edu/millanet/zowi/usecases/ConnectToZowiInteractorImpl.kt:23`):

- It first runs `ensurePaired(address)` once (outside the retries): if the robot is already
  bonded it returns immediately; otherwise `AndroidBtAdapterController.tryPair()` registers
  a receiver for `ACTION_PAIRING_REQUEST` and `ACTION_BOND_STATE_CHANGED`, calls
  `createBond()` and answers the PIN request with `setPin()`. Candidates, in order: the last
  PIN that worked (`SharedPreferences` `zowi_bluetooth`/`pairing_pin`), then `1234` (default
  of the HC-05 module, confirmed on a real Zowi on Android 16), `0000`, `1111`, `4321`. A
  wrong PIN ends in `HCI_ERR_AUTH_FAILURE` and the next candidate is tried (25 s timeout
  each). If all fail the connection fails and the wizard shows the connection error.
- It connects through `BTConnectionController.connect()`, which opens the RFCOMM SPP
  socket (`AndroidBtConnectionController.connect()`,
  `app/src/main/java/edu/millanet/zowi/adapters/AndroidBtConnectionController.kt:35`).
- It retries the connection with `RetryWithDelay(3, 1000)` and, as a last resort, one
  disable/re-enable cycle of Bluetooth
  (`ConnectToZowiInteractorImpl.kt:56-68`).
- It then waits (via `Single.zip`) for the robot name, app id and battery level, applying
  a **3-second timeout** that falls back to an empty `Maybe` (RxJava 2 does not allow
  `null`). `connectToZowiAndRetrieveData` therefore returns `Maybe<ConnectionSuccessData>`:
  empty means "connected but the robot did not answer". The wizard treats it as paired; the
  interactive screens show the "corrupted Zowi" dialog.

`pairing` and `connect` never run on the main thread (the wizard subscribes on
`Schedulers.io()`); the blocking RFCOMM connect and the system PIN dialog used to freeze the
app (ANR) when `enableBluetooth()` forced the main thread.

### 2.3 Naming & completing the wizard

On success, `WizardPresenterImpl.manageZowiConnectionSuccess()` (`:91`):

- If the robot still has a **factory name**, it shows an editable-name screen
  (`showConnectionSuccessWithEditableName`) and waits for the user to call
  `changeZowiName()` (`:59`), which sends a `NameSetCommand` and saves the chosen name.
- Otherwise it saves the name received from the robot.
- Either path ends in `wizardComplete(address)` (`:80`), which persists the device address
  via `sessionController.saveActiveZowiDeviceAddress(address)` and navigates to the
  completion screen.

### 2.4 Sequence diagram

```mermaid
sequenceDiagram
    actor User
    participant Splash as SplashPresenterImpl
    participant Wizard as WizardPresenterImpl
    participant Find as FindZowisInteractorImpl
    participant Adapter as AndroidBtAdapterController
    participant Connect as ConnectToZowiInteractorImpl
    participant Conn as AndroidBtConnectionController
    participant Session as SessionController

    User->>Splash: onContinueClicked()
    Splash->>Splash: isActiveSession? (loadActiveZowiDeviceAddress / hasDismissedWizard)
    alt no registered robot
        Splash->>Wizard: presentWizard()
        User->>Wizard: findZowis()
        Wizard->>Find: findZowis()
        Find->>Adapter: enableBluetooth() + startBTDiscovery()
        Note over Adapter: OS BT discovery (~12s), no app timeout
        Adapter-->>Find: ACTION_FOUND filtered (name "Zowi" / MAC "B4:9D:0B:3")
        Find-->>Wizard: findAllZowis -> showZowiFound(address) or showSeveralZowisFound(list)
        User->>Wizard: connectToZowi(address)
        Wizard->>Connect: connectToZowiAndRetrieveData(address)
        Connect->>Adapter: ensurePaired(address) (createBond + PIN 1234...)
        Connect->>Conn: connect() RFCOMM SPP socket
        Conn-->>Connect: status 2 (connecting) / 3 (connected)
        Connect-->>Wizard: ConnectionSuccessData (3s data timeout)
        alt factory name
            Wizard->>User: showConnectionSuccessWithEditableName()
            User->>Wizard: changeZowiName()
            Wizard->>Conn: NameSetCommand
        end
        Wizard->>Session: saveActiveZowiDeviceAddress(address)
        Wizard->>Wizard: presentWizardCompleteView()
    end
```

---

## 3. Connecting to a previously registered robot

After a robot's address is stored, the app reconnects to it automatically whenever an
interactive screen resumes, and manually via the reconnect button. This is the "registered
robot" path (as opposed to the Wizard's fresh-address path).

The connection logic lives in `InteractiveBasePresenterImpl.connectToZowi()`
(`app/src/main/java/edu/millanet/zowi/presenters/interactive/InteractiveBasePresenterImpl.java:179`),
which reads `sessionController.loadActiveZowiDeviceAddress()` and calls
`connectToZowiInteractor.connectToZowiAndRetrieveData(activeZowiAddress)`.

### 3.1 On resume of any interactive screen (`onResume`)

`InteractiveBaseActivity.onResume()`
(`app/src/main/java/edu/millanet/zowi/views/interactive/InteractiveBaseActivity.java:453`)
calls `getPresenter().manageConnection()`.

`InteractiveBasePresenterImpl.manageConnection()`
(`InteractiveBasePresenterImpl.java:48`) connects only when the robot is **not already
connected** and firmware is **not being flashed**, invoking `connectToZowi()`.

This fires every time one of the **11 activities** that extend `InteractiveBaseActivity`
returns to the foreground:

- `HomeViewActivity`
- `PadViewActivity`
- `TimelineActivity`
- `SettingsViewActivity`
- `CalibrationViewActivity`
- `AchievementsViewActivity`
- `ProjectViewActivity`
- `ProjectQuizViewActivity`
- `MouthsEditorActivity`
- `ZowiRunnerMinigameActivity`
- `MinigameBaseActivity` (base class for the ZowiSays / Mouths minigames)

### 3.2 Manual reconnect button in the status bar

The `zowiConnectButton` in the connection header
(`InteractiveBaseActivity.java:161`) sets `isConnecting = true` and calls
`manageConnection()`, following the same connection path as §3.1.

### 3.3 Sequence diagram

```mermaid
sequenceDiagram
    participant Activity as InteractiveBaseActivity
    participant Presenter as InteractiveBasePresenterImpl
    participant Conn as BTConnectionController
    participant Connect as ConnectToZowiInteractorImpl
    participant Session as SessionController

    Activity->>Activity: onResume()
    Activity->>Presenter: manageConnection()
    Presenter->>Conn: isConnected()? isSendingHexToZowi()?
    alt not connected and not flashing firmware
        Presenter->>Session: loadActiveZowiDeviceAddress()
        Session-->>Presenter: stored address
        Presenter->>Connect: connectToZowiAndRetrieveData(address)
        Connect->>Conn: connect() RFCOMM SPP socket
        Conn-->>Presenter: showZowiConnected()
    end
    Note over Activity,Presenter: Manual reconnect button calls the same manageConnection()
```

---

## 4. Disconnection & "Forget Zowi"

### 4.1 Disconnection (`stopConnection`)

`BTConnectionController.stopConnection()`
(`app/src/main/java/edu/millanet/zowi/adapters/AndroidBtConnectionController.kt:106`):

- Interrupts the reader thread.
- Closes the `BluetoothSocket`.
- Sets `connected = false` and emits connection status `0` (disconnected).

It is also wrapped by `ConnectToZowiInteractorImpl.disconnectFromZowi()`
(`zowi-core/src/main/kotlin/edu/millanet/zowi/usecases/ConnectToZowiInteractorImpl.kt:72`),
which waits 1 s after closing the socket.

> **Manual disconnect / connect.** While the robot is connected (also with low battery or
> modified program, but not while reprogramming) the status bar shows a *disconnect* button
> (`notification_bar_action_disconnect`, the log-in icon rotated 180°) that calls
> `InteractiveBasePresenter.disconnectZowi()`: it sets the in-memory flag
> `SessionController.isManuallyDisconnected()` and closes the socket. While the flag is set,
> `manageConnection()` (run on every `onResume`) does **not** reconnect. The *connect*
> button calls `connectZowi()`, which clears the flag. The flag is not persisted, so a
> restart connects again; forgetting the Zowi also clears it.

> **No automatic reconnection.** The connection-status listener in
> `InteractiveBasePresenterImpl` (`InteractiveBasePresenterImpl.java:154`) only updates the
> UI (shows "demo mode" or "disconnected"); it does **not** re-attempt a connection. A new
> connection only happens on the next `onResume` / manual button press (§3), or after the
> robot is re-registered.

### 4.2 "Forget Zowi" (unregister the robot)

Two ways lead to the same result (session reset + first screen of the wizard):

- **From the app** (Settings, below).
- **From Android**: if the robot is removed in the system Bluetooth settings,
  `InteractiveBasePresenterImpl.connectToZowi()` checks
  `ConnectToZowiInteractor.isZowiStillPaired()` on resume; when the stored address is no
  longer bonded it calls `sessionController.resetActiveZowi()` and `launchWizard()`
  instead of silently re-pairing.

Triggered from `SettingsViewActivity`, which shows a confirmation dialog
(`forgetZowiDialog`); on confirm it calls `SettingsPresenterImpl.forgetZowi()`
(`app/src/main/java/edu/millanet/zowi/presenters/interactive/settings/SettingsPresenterImpl.java:81`)
→ `ForgetZowiInteractorImpl.forgetZowi()`
(`zowi-core/src/main/kotlin/edu/millanet/zowi/usecases/ForgetZowiInteractorImpl.kt:13`):

1. `changeZowiNameInteractor.resetZowiNameToFactory()` — sends the factory-name command to
   the robot (only meaningful if still connected).
2. `sessionController.resetActiveZowi()` — removes `activeZowiDeviceAddress` and
   `activeZowiName` from `SharedPreferences`
   (`app/src/main/java/edu/millanet/zowi/adapters/AndroidCoreSessionController.kt:36`).
3. `connectionController.stopConnection()` — closes the socket (see §4.1).

The name reset is best-effort (`onErrorComplete()`): with the robot off or disconnected the
robot is forgotten anyway. On completion the view shows `showForgetZowiSuccess()` (a toast)
and `SettingsPresenterImpl.forgetZowi()` calls `launchWizard()`, which opens the wizard's
first screen (clearing the back stack).

### 4.3 Sequence diagram

```mermaid
sequenceDiagram
    actor User
    participant Settings as SettingsViewActivity
    participant Presenter as SettingsPresenterImpl
    participant Forget as ForgetZowiInteractorImpl
    participant Name as ChangeZowiNameInteractorImpl
    participant Conn as BTConnectionController
    participant Session as SessionController

    User->>Settings: tap "Forget Zowi" -> confirm dialog
    Settings->>Presenter: forgetZowi()
    Presenter->>Forget: forgetZowi()
    Forget->>Name: resetZowiNameToFactory() (if connected)
    Forget->>Session: resetActiveZowi() (clear SharedPreferences)
    Forget->>Conn: stopConnection() (close socket)
    Forget-->>Presenter: onComplete -> showForgetZowiSuccess()
    Note over Settings: next onResume finds no address -> demo mode / Wizard
```

---

## Important notes

- **No automatic reconnection after a disconnect.** The connection-status listener only
  updates the UI; reconnection happens only on `onResume`, the manual button, or after
  re-registration.
- **The Wizard uses a freshly discovered address, not the persisted one.** It is mutually
  exclusive with §3: the Wizard runs only when no robot is registered.
- **Discovery has no app-level timeout** (≈ 12 s OS window). The 3-second timeout in
  `ConnectToZowiInteractorImpl.kt:32` applies only to receiving robot data *after* a
  successful connection, in both the Wizard and the registered-robot paths.

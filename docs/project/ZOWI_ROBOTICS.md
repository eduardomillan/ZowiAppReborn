# ZOWI ROBOTICS PACKAGE

## Overview

The `com.bq.robotic` package contains the complete Android application code for interacting with BQ Zowi robots, designed to manage and program these educational robotic kits.

## Subpackages

### droid2ino

The `droid2ino` subpackage provides the Android user interface and Bluetooth communication layer for connecting to Zowi robots.

#### Key Components:

- **BluetoothConnection** (`BluetoothConnection.java`): Core Bluetooth communication handler that manages connection state, accepts incoming connections, and maintains connected threads. Supports both duplex (bidirectional) and simplex (read-only) communication modes.

- **DeviceListDialog** (`DeviceListDialog.java`): Custom dialog UI component that allows users to browse and select paired or discovered Zowi devices. Includes scanning functionality for finding new devices.

- **BaseBluetoothConnectionActivity** (`BaseBluetoothConnectionActivity.java`): Abstract base activity for applications that need Bluetooth connectivity. Handles connection lifecycle events, Bluetooth adapter management, and provides message handling for connection status updates.

- **BaseBluetoothSendOnlyActivity** (`BaseBluetoothSendOnlyActivity.java`): Specialized base activity for applications that only need to read data from Zowi robots (e.g., monitoring mode).

- **DialogListener** (`DialogListener.java`): Callback interface for handling user selections from the device list dialog.

- **DeviceListDialogStyle** (`DeviceListDialogStyle.java`): Manages UI styling for the device selection dialog, allowing customization of title text views.

- **Droid2InoConstants** (`Droid2InoConstants.java`): Collection of Android application-specific constants including Bluetooth UUID (00001101-0000-1000-8000-00805F9B34FB), message types, connection states, and UI string identifiers.

**Purpose**: This subpackage provides the necessary Android framework integration, user interface components, and Bluetooth connection infrastructure to enable device discovery and communication from the Android application.

### protocolSTK500v1 (removed)

The old BQ STK500v1 package was deleted on 2026-12-08: nothing used it. Firmware upload is `Stk500Uploader` in `zowi-core` and, after the migration, ZowiDesktop's `src/firmware`.

## Integration

These two subpackages work together to provide a complete solution for managing Zowi robots:

1. The **droid2ino** subpackage handles the Android application framework and user interaction
2. Firmware upload no longer lives here (see above)

**Usage Context**: This package is part of the "ZowiAppReborn" project, which revives and enhances the original 2016 BQ Android app for managing Zowi educational robots.
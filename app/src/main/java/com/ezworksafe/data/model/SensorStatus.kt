// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.data.model

/**
 * Represents the status of a device sensor.
 *
 * **Semantics:** The app reports whether a sensor *can be accessed*, not whether it is
 * currently in use. [Active] means the runtime permission is granted AND AppOps allows
 * hardware access. For WiFi/BT it means the radio is enabled.
 *
 * User-facing labels and colors live in the UI layer so this model stays Android-resource
 * free.
 */
sealed class SensorStatus {
    /** Permission granted and AppOps permits access (or radio is on for WiFi/BT). */
    data object Active : SensorStatus()

    /** Runtime permission not granted by the user. */
    data object Denied : SensorStatus()

    /** Device-wide restriction, such as a disabled radio or a verified system privacy block. */
    data object Blocked : SensorStatus()

    /** Access could not be determined; do not claim either allowed or blocked. */
    data object Unknown : SensorStatus()

    /** Sensor hardware or system service not available on this device. */
    data object Unavailable : SensorStatus()
}

/** Identifies which device sensor is being queried. */
enum class SensorType {
    WIFI,
    BLUETOOTH,
    MICROPHONE,
    CAMERA
}

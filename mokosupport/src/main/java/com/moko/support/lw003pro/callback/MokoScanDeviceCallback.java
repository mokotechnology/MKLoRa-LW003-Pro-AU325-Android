package com.moko.support.lw003pro.callback;

import com.moko.support.lw003pro.entity.DeviceInfo;

public interface MokoScanDeviceCallback {
    void onStartScan();

    void onScanDevice(DeviceInfo device);

    void onStopScan();
}

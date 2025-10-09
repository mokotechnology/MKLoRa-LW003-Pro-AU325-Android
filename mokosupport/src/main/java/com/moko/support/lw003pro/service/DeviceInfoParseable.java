package com.moko.support.lw003pro.service;

import com.moko.support.lw003pro.entity.DeviceInfo;

public interface DeviceInfoParseable<T> {
    T parseDeviceInfo(DeviceInfo deviceInfo);
}

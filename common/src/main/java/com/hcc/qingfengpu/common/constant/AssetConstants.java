package com.hcc.qingfengpu.common.constant;

import java.util.Set;

public class AssetConstants {

    public static final Set<String> DEVICE_TYPES = Set.of("PANEL", "CONTROLLER", "INVERTER");

    public static final String TARGET_TYPE_REGION = "REGION";
    public static final String TARGET_TYPE_STATION = "STATION";
    public static final String TARGET_TYPE_DEVICE = "DEVICE";
    public static final Set<String> TARGET_TYPES = Set.of(TARGET_TYPE_REGION, TARGET_TYPE_STATION, TARGET_TYPE_DEVICE);
}

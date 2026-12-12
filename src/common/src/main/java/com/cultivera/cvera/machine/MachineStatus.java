package com.cultivera.cvera.machine;

/** Stable display reasons. Only the logical server assigns the active reason. */
public enum MachineStatus {
    IDLE,
    RUNNING,
    NO_POWER,
    BLOCKED,
    REDSTONE,
    INVALID,
    DETACHED,
    NEED_TOOL,
    NEED_DISH,
    READY,
    NEED_WATER,
    NEED_BOOST
}

package com.hostel.outpass.entity;

public enum PassType {
    LOCAL, HOME, EMERGENCY, SPECIAL;

    /** Home and emergency passes need the parent as well as the warden. */
    public boolean requiresParent() {
        return this == HOME || this == EMERGENCY;
    }
}

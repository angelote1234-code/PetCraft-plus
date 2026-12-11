package com.evandev.redomesticate.platform;

import com.evandev.redomesticate.platform.services.IPlatformHelper;

public class Services {
    public static final IPlatformHelper PLATFORM = new com.evandev.redomesticate.fabric.platform.FabricPlatformHelper();
}

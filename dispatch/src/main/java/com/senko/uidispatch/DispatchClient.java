package com.senko.uidispatch;

import net.fabricmc.api.ClientModInitializer;

public final class DispatchClient implements ClientModInitializer {
    @Override public void onInitializeClient() { Journal.loadPrefs(); }
}

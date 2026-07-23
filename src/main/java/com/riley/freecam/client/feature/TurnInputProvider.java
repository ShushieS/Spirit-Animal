package com.riley.freecam.client.feature;

public interface TurnInputProvider {
    boolean handleTurn(double deltaYaw, double deltaPitch);
}

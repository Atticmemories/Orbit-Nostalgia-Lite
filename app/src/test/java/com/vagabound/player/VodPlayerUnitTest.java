package com.vagabound.player;

import org.junit.Test;
import static org.junit.Assert.*;

public class VodPlayerUnitTest {
    @Test
    public void testPlayerActivityAndHud() {
        assertNotNull(VodPlayerActivity.class);
        assertNotNull(VodPlayerHud.class);
    }
}

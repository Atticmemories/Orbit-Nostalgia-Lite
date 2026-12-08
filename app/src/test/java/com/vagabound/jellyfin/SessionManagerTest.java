package com.vagabound.jellyfin;

import org.junit.Test;
import static org.junit.Assert.*;

public class SessionManagerTest {
    @Test
    public void testSessionManagerExists() {
        assertNotNull(SessionManager.class);
    }
}

package com.vanipy.menit;

import static org.junit.Assert.*;
import org.junit.Test;

/** The name shown for a package: the catalog name, or the package itself when it is unlisted. */
public class DisplayNameTest {
    @Test public void aListedPackageUsesItsName() {
        assertEquals("ChatGPT", AiCatalog.displayName("com.openai.chatgpt"));
        assertEquals("Chrome", AiCatalog.displayName("com.android.chrome"));
    }

    @Test public void anUnlistedPackageFallsBackToItsPackageName() {
        assertEquals("com.example.ghost", AiCatalog.displayName("com.example.ghost"));
    }
}

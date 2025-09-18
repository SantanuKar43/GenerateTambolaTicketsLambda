package com.github.santanukar43.util;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class Base62UtilTest {

    @Test
    public void test() {
        assertEquals(2276, Base62Util.decodeBase62("ai"));
    }

}
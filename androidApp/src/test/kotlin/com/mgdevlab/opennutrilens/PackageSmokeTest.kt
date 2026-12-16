package com.mgdevlab.opennutrilens

import kotlin.test.Test
import kotlin.test.assertEquals

class PackageSmokeTest {

    @Test
    fun applicationPackageIsMgDevLab() {
        assertEquals("com.mgdevlab.opennutrilens", PackageSmokeTest::class.java.`package`?.name)
    }
}

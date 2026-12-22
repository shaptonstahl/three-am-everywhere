package us.haptonstahl.threeam

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class VersionTest {
    private fun read(name: String) = File(System.getProperty("repo.root"), name).readText()

    @Test fun `VERSION, README and CHANGELOG agree`() {
        val version = read("VERSION").trim()
        assertEquals(version, Regex("""(?m)^Version: (\S+)""").find(read("README.md"))?.groupValues?.get(1))
        assertEquals(version, Regex("""(?m)^## (\S+)""").find(read("CHANGELOG.md"))?.groupValues?.get(1))
    }
}

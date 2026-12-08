package com.viewlint.analyzer.resources

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DimensionResourceIndexTest {
    @Test fun `resolves default values and aliases`() {
        val root = Files.createTempDirectory("viewlint-dimens").toFile()
        try {
            write(root, "values/dimens.xml", """<resources><dimen name="base">16dp</dimen><dimen name="card">@dimen/base</dimen></resources>""")
            val index = DimensionResourceIndex.fromFiles(listOf(File(root, "values/dimens.xml")))
            val result = index.resolve("@dimen/card")
            assertEquals(DimensionResourceIndex.Status.RESOLVED, result.status)
            assertEquals(16.0, result.valueDp!!, 0.0)
            assertEquals(listOf("card", "base"), result.chain)
        } finally { root.deleteRecursively() }
    }

    @Test fun `selects the most specific compatible width qualifier`() {
        val root = Files.createTempDirectory("viewlint-dimens-qualifier").toFile()
        try {
            write(root, "values/dimens.xml", """<resources><dimen name="panel">320dp</dimen></resources>""")
            write(root, "values-sw600dp/dimens.xml", """<resources><dimen name="panel">480dp</dimen></resources>""")
            write(root, "values-sw840dp/dimens.xml", """<resources><dimen name="panel">600dp</dimen></resources>""")
            val files = listOf("values", "values-sw600dp", "values-sw840dp").map { File(root, "$it/dimens.xml") }
            val index = DimensionResourceIndex.fromFiles(files)
            assertEquals(320.0, index.resolve("panel").valueDp!!, 0.0)
            assertEquals(480.0, index.resolve("panel", DimensionResourceIndex.Configuration(smallestWidthDp = 700)).valueDp!!, 0.0)
            assertEquals(600.0, index.resolve("panel", DimensionResourceIndex.Configuration(smallestWidthDp = 900)).valueDp!!, 0.0)
        } finally { root.deleteRecursively() }
    }

    @Test fun `keeps missing unsupported and cyclic resources explicit`() {
        val root = Files.createTempDirectory("viewlint-dimens-unknown").toFile()
        try {
            write(root, "values/dimens.xml", """<resources><dimen name="a">@dimen/b</dimen><dimen name="b">@dimen/a</dimen><dimen name="fraction">50%</dimen></resources>""")
            val index = DimensionResourceIndex.fromFiles(listOf(File(root, "values/dimens.xml")))
            assertEquals(DimensionResourceIndex.Status.CYCLE, index.resolve("a").status)
            assertEquals(DimensionResourceIndex.Status.UNSUPPORTED_VALUE, index.resolve("fraction").status)
            assertEquals(DimensionResourceIndex.Status.NOT_FOUND, index.resolve("missing").status)
            assertNull(index.resolve("fraction").valueDp)
        } finally { root.deleteRecursively() }
    }


    @Test fun `does not treat unsupported qualified overrides as default resources`() {
        val root = Files.createTempDirectory("viewlint-dimens-unsupported-qualifier").toFile()
        try {
            write(root, "values/dimens.xml", """<resources><dimen name="panel">320dp</dimen></resources>""")
            write(root, "values-night/dimens.xml", """<resources><dimen name="panel">480dp</dimen></resources>""")
            val index = DimensionResourceIndex.fromFiles(
                listOf(File(root, "values/dimens.xml"), File(root, "values-night/dimens.xml"))
            )
            assertEquals(DimensionResourceIndex.Status.UNSUPPORTED_VALUE, index.resolve("panel").status)
            assertNull(index.resolve("panel").valueDp)
        } finally { root.deleteRecursively() }
    }

    private fun write(root: File, relative: String, content: String) {
        File(root, relative).apply { parentFile.mkdirs(); writeText(content) }
    }
}

package com.viewlint.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class AnalysisScopeTest {

    @Test
    fun `reuses values within one scope and clears them after analysis`() {
        var computations = 0
        val first = Any()

        AnalysisScope.withScope {
            val initial = AnalysisScope.getOrCompute("xml-layout", "/project/res/layout/main.xml") {
                computations++
                first
            }
            val repeated = AnalysisScope.getOrCompute("xml-layout", "/project/res/layout/main.xml") {
                computations++
                Any()
            }

            assertSame(first, initial)
            assertSame(initial, repeated)
            assertEquals(1, computations)
        }

        val nextAnalysis = Any()
        val afterScope = AnalysisScope.withScope {
            AnalysisScope.getOrCompute("xml-layout", "/project/res/layout/main.xml") {
                computations++
                nextAnalysis
            }
        }

        assertSame(nextAnalysis, afterScope)
        assertEquals(2, computations)
    }

    @Test
    fun `keeps nested scopes attached to the outer analysis`() {
        var computations = 0

        AnalysisScope.withScope {
            val outer = AnalysisScope.getOrCompute("compose", "/project/src/Main.kt") {
                computations++
                Any()
            }

            val nested = AnalysisScope.withScope {
                AnalysisScope.getOrCompute("compose", "/project/src/Main.kt") {
                    computations++
                    Any()
                }
            }

            val afterNested = AnalysisScope.getOrCompute("compose", "/project/src/Main.kt") {
                computations++
                Any()
            }

            assertSame(outer, nested)
            assertSame(outer, afterNested)
        }

        assertEquals(1, computations)
    }

    @Test
    fun `does not cache calls made outside an analysis scope`() {
        var computations = 0

        val first = AnalysisScope.getOrCompute("xml-dom", "/project/AndroidManifest.xml") {
            computations++
            Any()
        }
        val second = AnalysisScope.getOrCompute("xml-dom", "/project/AndroidManifest.xml") {
            computations++
            Any()
        }

        assertNotSame(first, second)
        assertEquals(2, computations)
    }
}

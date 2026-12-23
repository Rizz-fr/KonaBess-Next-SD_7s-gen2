package com.ireddragonicy.konabessnext.core.scanner

import com.ireddragonicy.konabessnext.model.LevelPresets
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Snapdragon 7s Gen 2 (SM7435 / Parrot, Adreno 710) layout: six speed-bin tables,
 * 416-level RPMh scale (TURBO_L1 = 0x1a0 = 416).
 * The snippet is a trimmed copy of the stock garnet/parrot-gpu.dtsi structure.
 */
class Sm7435ScannerTest {

    private val snippet = """
/dts-v1/;
/ {
    model = "Qualcomm Technologies, Inc. SM7435 SoC";

    soc {
        qcom,kgsl-3d0@3d00000 {
            compatible = "qcom,adreno-gpu-gen7-3-0", "qcom,kgsl-3d0";
            qcom,gpu-model = "Adreno710v1";

            qcom,gpu-pwrlevel-bins {
                compatible = "qcom,gpu-pwrlevel-bins";

                qcom,gpu-pwrlevels-0 {
                    qcom,speed-bin = <0x0>;
                    qcom,initial-pwrlevel = <0x7>;

                    qcom,gpu-pwrlevel@0 {
                        reg = <0x0>;
                        qcom,level = <0x1a0>;
                    };
                    qcom,gpu-pwrlevel@1 {
                        reg = <0x1>;
                        qcom,level = <0x180>;
                    };
                    qcom,gpu-pwrlevel@2 {
                        reg = <0x2>;
                        qcom,level = <0x140>;
                    };
                };

                qcom,gpu-pwrlevels-1 {
                    qcom,speed-bin = <0xbe>;
                    qcom,initial-pwrlevel = <0x7>;

                    qcom,gpu-pwrlevel@0 {
                        reg = <0x0>;
                        qcom,level = <0x1a0>;
                    };
                    qcom,gpu-pwrlevel@1 {
                        reg = <0x1>;
                        qcom,level = <0x180>;
                    };
                };

                qcom,gpu-pwrlevels-2 {
                    qcom,speed-bin = <0xc6>;
                    qcom,initial-pwrlevel = <0x7>;

                    qcom,gpu-pwrlevel@0 {
                        reg = <0x0>;
                        qcom,level = <0x1a0>;
                    };
                    qcom,gpu-pwrlevel@1 {
                        reg = <0x1>;
                        qcom,level = <0x180>;
                    };
                };
            };
        };
    };
};
    """.trimIndent()

    @Test
    fun scanner_reads_speed_bin_values_per_bin() = runBlocking {
        val result = DtsScanner.scanContent(snippet, 5)

        assertTrue("scan should be valid", result.isValid)
        assertEquals(3, result.binCount)
        assertEquals(listOf(0L, 190L, 198L), result.binSpeedBins)
        assertEquals(416, result.levelCount)
    }

    @Test
    fun bin_descriptions_include_speed_bin_value() = runBlocking {
        val result = DtsScanner.scanContent(snippet, 5)
        val chip = DtsScanner.toChipDefinition(result)

        assertEquals("Speed Bin 0 (speed-bin 0)", chip.binDescriptions?.get(0))
        assertEquals("Speed Bin 1 (speed-bin 190)", chip.binDescriptions?.get(1))
        // speed-bin 198 is the recommended table for SM7435 (index 5 in the stock 6-bin garnet DTS)
        assertEquals("Speed Bin 2 (speed-bin 198) - recommended", chip.binDescriptions?.get(2))
    }

    @Test
    fun sm7435_maps_to_standard_416_preset() = runBlocking {
        val result = DtsScanner.scanContent(snippet, 5)
        val chip = DtsScanner.toChipDefinition(result)

        assertEquals("standard_416", chip.levelPreset)
    }

    @Test
    fun sm7435_preset_wins_over_level_count_fallback() {
        // With levelCount 480 the fallback would pick kalama_480; the model match must win.
        assertEquals("standard_416", LevelPresets.inferPreset("Qualcomm Technologies, Inc. SM7435 SoC", 480))
    }

    @Test
    fun non_sm7435_chip_is_not_detected_as_sm7435() {
        assertTrue(!LevelPresets.isSm7435("Qualcomm Technologies, Inc. SM8150 v2 SoC", null))
    }

    @Test
    fun adreno710_gpu_model_maps_to_standard_416_preset() {
        assertEquals("standard_416", LevelPresets.inferPreset("Adreno710v1", 480))
    }
}

package com.platform.aix.tcm;

import com.platform.aix.tcm.support.TcmTextUtils;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TcmTextUtilsTest {

    @Test
    void regexEscapeStopsUserInputFromChangingAlternation() {
        String out = TcmTextUtils.buildAnyRegex(Arrays.asList("失眠", "a+b", "("));
        assertEquals("失眠|a\\+b|\\(", out);
    }

    @Test
    void likePatternEscapesWildcardsAndLowercases() {
        String pattern = TcmTextUtils.toLikePattern("A_B%c");
        assertEquals("%a\\_b\\%c%", pattern);
        assertEquals(null, TcmTextUtils.toLikePattern("   "));
    }

    @Test
    void splitTermsHandlesChineseAndLatinSeparators() {
        assertTrue(TcmTextUtils.splitTerms("失眠 心悸，乏力;头晕").contains("失眠"));
        assertEquals(4, TcmTextUtils.splitTerms("失眠 心悸，乏力;头晕").size());
    }
}

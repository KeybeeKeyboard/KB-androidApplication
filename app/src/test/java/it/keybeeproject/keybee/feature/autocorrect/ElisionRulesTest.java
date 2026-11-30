package it.keybeeproject.keybee.feature.autocorrect;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ElisionRulesTest {

    private static final ElisionRules RULES = ElisionRules.parse(Arrays.asList("initials\taeiouh", "prefix\tl'", "prefix\tdell'", "prefix\tc'",
            "", "prefix\tnope", "prefix\t'", "unknown\tx"));

    @Test
    public void expandsBeforeVowelAndH() {
        assertEquals(Arrays.asList("l'amico"), RULES.expand("lamico"));
        assertEquals(Arrays.asList("c'ho"), RULES.expand("cho"));
        assertEquals(Arrays.asList("c'è"), RULES.expand("cè"));
    }

    @Test
    public void expandsEveryMatchingPrefix() {
        List<String> forms = RULES.expand("dellacqua");
        assertEquals(Arrays.asList("dell'acqua"), forms);
    }

    @Test
    public void ignoresConsonantsAndExistingApostrophes() {
        assertTrue(RULES.expand("lpane").isEmpty());
        assertTrue(RULES.expand("l'amico").isEmpty());
        assertTrue(RULES.expand("l").isEmpty());
    }

    @Test
    public void extractsElidedWord() {
        assertEquals("amico", ElisionRules.getElidedWord("l'amico"));
    }

    @Test
    public void emptyRulesExpandNothing() {
        assertTrue(ElisionRules.empty().expand("lamico").isEmpty());
    }

    @Test
    public void readsElidableInitialsFromData() {
        ElisionRules onlyVowelA = ElisionRules.parse(Arrays.asList("initials\ta", "prefix\tl'"));
        assertEquals(Arrays.asList("l'amico"), onlyVowelA.expand("lamico"));
        assertTrue(onlyVowelA.expand("lho").isEmpty());
    }

    @Test
    public void recognisesElidedForms() {
        assertTrue(RULES.isElidedForm("l'amico"));
        assertTrue(RULES.isElidedForm("dell'acqua"));
        assertFalse(RULES.isElidedForm("l'pane"));
        assertFalse(RULES.isElidedForm("x'amico"));
        assertFalse(RULES.isElidedForm("l'"));
        assertFalse(RULES.isElidedForm("'amico"));
        assertFalse(RULES.isElidedForm("l'a'mico"));
        assertFalse(RULES.isElidedForm("amico"));
    }
}

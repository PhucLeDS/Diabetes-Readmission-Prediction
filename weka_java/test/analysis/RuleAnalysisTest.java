package analysis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static analysis.RuleAnalysis.Match.NO;
import static analysis.RuleAnalysis.Match.UNKNOWN;
import static analysis.RuleAnalysis.Match.YES;

class RuleAnalysisTest {
    @Test
    void unknownRuleConditionsFollowThreeValuedConjunction() {
        assertSame(YES, YES.and(YES));
        assertSame(UNKNOWN, YES.and(UNKNOWN));
        assertSame(UNKNOWN, UNKNOWN.and(YES));
        assertSame(UNKNOWN, UNKNOWN.and(UNKNOWN));
        assertSame(NO, NO.and(UNKNOWN));
        assertSame(NO, UNKNOWN.and(NO));
    }
}

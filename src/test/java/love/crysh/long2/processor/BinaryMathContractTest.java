package love.crysh.long2.processor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

class BinaryMathContractTest extends ProcessorTestSupport {
    @Test
    void acceptsConcreteStaticSignatures() throws IOException {
        assertCompiles("""
                class Target implements love.crysh.long2.BinaryMath {
                    public static Target fma(love.crysh.long2.Binary<?> a,
                            love.crysh.long2.Binary<?> b, love.crysh.long2.Binary<?> c) { return null; }
                    public static Target sqrt(love.crysh.long2.Binary<?> value) { return null; }
                    public static Target scalb(love.crysh.long2.Binary<?> value, long scaleFactor) { return null; }
                    public static Target ieeeRemainder(love.crysh.long2.Binary<?> dividend,
                            love.crysh.long2.Binary<?> divisor) { return null; }
                    public static Target abs(love.crysh.long2.Binary<?> value) { return null; }
                }
                """);
    }

    @Test
    void rejectsInstanceMethodsAndContractTypedReturns() throws IOException {
        var result = compile("""
                class Target implements love.crysh.long2.BinaryMath {
                    public Target fma(Target b, Target c) { return this; }
                    public static love.crysh.long2.BinaryMath sqrt(Target value) { return value; }
                    public static Target scalb(Target value, int scaleFactor) { return value; }
                    public Target ieeeRemainder(Target divisor) { return this; }
                    public Target abs() { return this; }
                }
                """);
        assertFalse(result.success());
        assertTrue(result.messages().contains("fma("), result.messages());
        assertTrue(result.messages().contains("sqrt("), result.messages());
        assertTrue(result.messages().contains("scalb("), result.messages());
        assertTrue(result.messages().contains("ieeeRemainder("), result.messages());
        assertTrue(result.messages().contains("abs("), result.messages());
    }
}

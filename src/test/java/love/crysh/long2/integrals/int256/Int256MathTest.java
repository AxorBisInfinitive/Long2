package love.crysh.long2.integrals.int256;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.integrals.Int256;
import love.crysh.long2.integrals.IntMathTestSupport;

class Int256MathTest extends IntMathTestSupport<Int256> {
    @Override
    protected Int256 parse(String value) {
        return Int256.parseInt(value);
    }

    @Override
    protected Int256 abs(Int256 value) {
        return Int256.abs(value);
    }

    @Override
    protected Int256 max(Int256 a, Int256 b) {
        return Int256.max(a, b);
    }

    @Override
    protected Int256 min(Int256 a, Int256 b) {
        return Int256.min(a, b);
    }

    @Override
    protected Int256 ofFloor(double value) {
        return Int256.ofFloor(value);
    }

    @Override
    protected Int256 ofFloor(Binary<?> value) {
        return Int256.ofFloor(value);
    }
}

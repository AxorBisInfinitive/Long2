package love.crysh.long2.integrals.int512;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.integrals.Int512;
import love.crysh.long2.integrals.IntMathTestSupport;

class Int512MathTest extends IntMathTestSupport<Int512> {
    @Override
    protected Int512 parse(String value) {
        return Int512.parseInt(value);
    }

    @Override
    protected Int512 abs(Int512 value) {
        return Int512.abs(value);
    }

    @Override
    protected Int512 max(Int512 a, Int512 b) {
        return Int512.max(a, b);
    }

    @Override
    protected Int512 min(Int512 a, Int512 b) {
        return Int512.min(a, b);
    }

    @Override
    protected Int512 ofFloor(double value) {
        return Int512.ofFloor(value);
    }

    @Override
    protected Int512 ofFloor(Binary<?> value) {
        return Int512.ofFloor(value);
    }
}

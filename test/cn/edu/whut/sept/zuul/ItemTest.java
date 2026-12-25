package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * {@link Item} 值对象的单元测试。
 */
class ItemTest
{
    /**
     * 验证构造器保存规范化后的字段并可正确格式化显示。
     */
    @Test
    void storesTrimmedValuesAndFormatsDisplayText()
    {
        Item item = new Item("  cookie  ", "  a magic cookie  ", 0.2);

        assertEquals("cookie", item.getName());
        assertEquals("a magic cookie", item.getDescription());
        assertEquals(0.2, item.getWeight(), 1.0e-9);
        assertEquals("cookie - a magic cookie (0.2 kg)", item.toString());
    }

    /**
     * 验证空白或缺失名称、描述会被拒绝。
     */
    @Test
    void rejectsBlankNameAndDescription()
    {
        assertThrows(IllegalArgumentException.class, () -> new Item(null, "valid", 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Item("  ", "valid", 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Item("map", null, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Item("map", "   ", 1.0));
    }

    /**
     * 验证零、负数、NaN 和无穷大重量都不合法。
     */
    @Test
    void rejectsNonPositiveOrNonFiniteWeight()
    {
        double[] invalidWeights = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY};

        for(double weight : invalidWeights)
        {
            assertThrows(IllegalArgumentException.class,
                    () -> new Item("map", "a campus map", weight));
        }
    }
}

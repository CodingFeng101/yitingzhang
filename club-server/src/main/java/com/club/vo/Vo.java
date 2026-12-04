package com.club.vo;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Vo {
    private Vo() {}

    public static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            result.put((String) pairs[index], pairs[index + 1]);
        }
        return result;
    }
}

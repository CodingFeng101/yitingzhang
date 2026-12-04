package com.club.mapper;

import java.util.ArrayList;
import java.util.List;

public final class Sql {
    private final StringBuilder text = new StringBuilder();
    private final List<Object> values = new ArrayList<>();

    public Sql(String fragment, Object... parameters) {
        append(fragment, parameters);
    }

    // SQL 片段来自代码，请求值只通过参数绑定。
    public Sql append(String fragment, Object... parameters) {
        String[] pieces = fragment.split("\\?", -1);
        if (pieces.length != parameters.length + 1) {
            throw new IllegalArgumentException("SQL 参数数量不匹配");
        }
        text.append(pieces[0]);
        for (int index = 0; index < parameters.length; index++) {
            text.append("#{sql.values[").append(values.size()).append("],jdbcType=NULL}");
            values.add(parameters[index]);
            text.append(pieces[index + 1]);
        }
        return this;
    }

    public Sql and(String condition, Object... parameters) {
        return append(" AND " + condition, parameters);
    }

    public Sql equal(String column, Object value) {
        return value == null ? this : and(column + " = ?", value);
    }

    public Sql keyword(String keyword, String... columns) {
        if (keyword == null || keyword.isBlank()) {
            return this;
        }
        text.append(" AND (");
        String needle = keyword.strip();
        for (int index = 0; index < columns.length; index++) {
            if (index > 0) {
                text.append(" OR ");
            }
            append("LOCATE(?, " + columns[index] + ") > 0", needle);
        }
        text.append(")");
        return this;
    }

    public String getText() { return text.toString(); }
    public List<Object> getValues() { return values; }
}

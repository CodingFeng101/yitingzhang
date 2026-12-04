package com.club.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.club.common.BizException;
import com.club.common.PageResult;
import com.club.mapper.ProjectionMapper;
import com.club.mapper.Sql;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Queries {
    private final ProjectionMapper mapper;

    public List<Map<String, Object>> rows(Sql sql) {
        return mapper.rows(sql).stream().map(Queries::camelCase).toList();
    }

    public Map<String, Object> one(Sql sql) {
        List<Map<String, Object>> rows = rows(sql);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public long count(Sql sql) {
        return ((Number) one(sql).get("count")).longValue();
    }

    public PageResult<Map<String, Object>> page(Sql sql, int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1) {
            throw BizException.bad("页码和每页数量必须大于 0");
        }
        Page<Map<String, Object>> request = new Page<>(pageNum, pageSize);
        request.setOptimizeJoinOfCountSql(false);
        var result = mapper.page(request, sql);
        return new PageResult<>(result.getRecords().stream().map(Queries::camelCase).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    public int execute(Sql sql) { return mapper.execute(sql); }

    private static Map<String, Object> camelCase(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        row.forEach((key, value) -> {
            StringBuilder name = new StringBuilder();
            for (String part : key.split("_")) {
                if (!name.isEmpty()) {
                    name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
                } else {
                    name.append(part);
                }
            }
            result.put(name.toString(), value);
        });
        return result;
    }
}

package com.club.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.SelectProvider;
import org.apache.ibatis.annotations.UpdateProvider;

public interface ProjectionMapper {
    @SelectProvider(type = Statement.class, method = "render")
    List<Map<String, Object>> rows(@Param("sql") Sql sql);

    @SelectProvider(type = Statement.class, method = "render")
    IPage<Map<String, Object>> page(IPage<Map<String, Object>> page, @Param("sql") Sql sql);

    @UpdateProvider(type = Statement.class, method = "render")
    int execute(@Param("sql") Sql sql);

    class Statement {
        public static String render(@Param("sql") Sql sql) {
            return sql.getText();
        }
    }
}

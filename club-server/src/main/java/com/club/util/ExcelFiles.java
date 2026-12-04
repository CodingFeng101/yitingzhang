package com.club.util;

import com.alibaba.excel.EasyExcel;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ExcelFiles {
    private ExcelFiles() {}

    public static void write(HttpServletResponse response, String filename, String sheet,
                             List<String> columns, List<List<Object>> rows) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String encoded = URLEncoder.encode(filename + ".xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        EasyExcel.write(response.getOutputStream())
                .autoCloseStream(false)
                .head(columns.stream().map(List::of).toList())
                .sheet(sheet).doWrite(rows);
    }

    public static List<Object> row(Map<String, Object> source, String... columns) {
        List<Object> values = new ArrayList<>();
        for (String column : columns) {
            Object value = source.get(column);
            values.add(value instanceof LocalDateTime date ? ClubTime.FORMAT.format(date) : value);
        }
        return values;
    }
}

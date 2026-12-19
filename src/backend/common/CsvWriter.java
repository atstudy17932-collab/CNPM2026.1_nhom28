package com.bluemoon.common;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.stream.Collectors;

/** Xuất file CSV (Excel mở được, có BOM để hiển thị đúng tiếng Việt). */
public final class CsvWriter {
    private CsvWriter() {}

    public static void write(HttpServletResponse resp, String filename, List<String> header, List<List<Object>> rows)
            throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        PrintWriter w = resp.getWriter();
        w.print('\uFEFF');
        w.println(line(header));
        for (List<Object> r : rows) w.println(line(r));
        w.flush();
    }

    private static String line(List<?> cells) {
        return cells.stream().map(c -> "\"" + (c == null ? "" : c.toString().replace("\"", "\"\"")) + "\"")
                .collect(Collectors.joining(","));
    }
}

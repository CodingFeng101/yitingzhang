package com.club.util;

import com.club.common.BizException;
import com.club.dto.Requests.Audit;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

public final class Rules {
    private Rules() {}

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw BizException.bad(message);
        }
    }

    public static <T> T found(T value, String name) {
        if (value == null) {
            throw BizException.missing(name);
        }
        return value;
    }

    public static void status(int value, int... allowed) {
        require(Arrays.stream(allowed).anyMatch(candidate -> candidate == value), "状态参数无效");
    }

    public static String auditReason(Audit form) {
        status(form.status(), 1, 2);
        if (form.status() == 1) {
            return null;
        }
        require(form.auditReason() != null && !form.auditReason().isBlank(), "请填写驳回原因");
        return form.auditReason().strip();
    }

    public static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public static String richText(String value) {
        if (value == null) {
            return null;
        }
        Safelist tags = Safelist.relaxed()
                .addTags("figure", "figcaption", "caption", "thead", "tbody", "tfoot", "span")
                .addAttributes("pre", "class").addAttributes("code", "class")
                .addAttributes("td", "rowspan", "colspan").addAttributes("th", "rowspan", "colspan")
                .removeProtocols("img", "src", "ftp");
        String clean = Jsoup.clean(value, "http://localhost/", tags.preserveRelativeLinks(true));
        require(clean.getBytes(StandardCharsets.UTF_8).length <= 65535, "正文内容过长");
        return clean;
    }
}

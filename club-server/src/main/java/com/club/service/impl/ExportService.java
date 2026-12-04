package com.club.service.impl;

import com.club.util.ExcelFiles;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExportService {
    private final ClubService clubs;
    private final ActivityService activities;
    private final AttendanceService attendance;

    public void members(HttpServletResponse response) throws IOException {
        String filename = clubs.leaderClub(false).getName() + "-成员名单";
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> member : clubs.exportMembers()) {
            var row = ExcelFiles.row(member, "realName", "studentNo");
            Object gender = member.get("gender");
            row.add(gender instanceof Number value ? switch (value.intValue()) {
                case 1 -> "男";
                case 2 -> "女";
                default -> "未知";
            } : "未知");
            row.addAll(ExcelFiles.row(member, "college", "major", "phone", "position", "joinTime"));
            rows.add(row);
        }
        ExcelFiles.write(response, filename, "成员名单",
                List.of("姓名", "学号", "性别", "学院", "专业", "手机", "职务", "入社时间"), rows);
    }

    public void signups(long id, HttpServletResponse response) throws IOException {
        String filename = activities.owned(id, false).getTitle() + "-报名名单";
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> signup : attendance.export(id)) {
            List<Object> row = new ArrayList<>();
            row.add(rows.size() + 1);
            row.addAll(ExcelFiles.row(signup, "realName", "studentNo", "college", "major", "phone", "createTime"));
            row.add(((Number) signup.get("checkedIn")).intValue() == 1 ? "是" : "否");
            row.addAll(ExcelFiles.row(signup, "checkinTime", "remark"));
            rows.add(row);
        }
        ExcelFiles.write(response, filename, "报名名单",
                List.of("序号", "姓名", "学号", "学院", "专业", "手机", "报名时间", "是否签到", "签到时间", "备注"), rows);
    }
}

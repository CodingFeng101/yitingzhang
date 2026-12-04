package com.club.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

public final class Requests {
    private Requests() {}

    public record Registration(
            @NotBlank(message = "请输入用户名")
            @Pattern(regexp = "[a-zA-Z0-9_]{4,20}", message = "用户名须为 4–20 位字母、数字或下划线") String username,
            @NotBlank(message = "请输入密码") @Size(min = 6, max = 20, message = "密码须为 6–20 位") String password,
            @NotBlank(message = "请输入真实姓名") @Size(max = 32, message = "真实姓名不能超过 32 字") String realName,
            @Size(max = 32, message = "学号不能超过 32 字") String studentNo,
            @Min(value = 0, message = "性别参数无效") @Max(value = 2, message = "性别参数无效") Integer gender,
            @Size(max = 64, message = "学院不能超过 64 字") String college,
            @Size(max = 64, message = "专业不能超过 64 字") String major,
            @Size(max = 20, message = "手机号不能超过 20 字") String phone, String role) {}

    public record Login(@NotBlank(message = "请输入用户名") String username,
                        @NotBlank(message = "请输入密码") String password) {}

    @Getter
    @Setter
    public static final class Profile {
        @Size(max = 32, message = "真实姓名不能超过 32 字")
        private String realName;
        @Min(value = 0, message = "性别参数无效")
        @Max(value = 2, message = "性别参数无效")
        private Integer gender;
        @Size(max = 255, message = "头像地址不能超过 255 字")
        private String avatar;
        @Size(max = 20, message = "手机号不能超过 20 字")
        private String phone;
        @Email(message = "邮箱格式不正确")
        @Size(max = 64, message = "邮箱不能超过 64 字")
        private String email;
        @Size(max = 64, message = "学院不能超过 64 字")
        private String college;
        @Size(max = 64, message = "专业不能超过 64 字")
        private String major;
        @Size(max = 255, message = "个人简介不能超过 255 字")
        private String bio;
        @Size(max = 32, message = "学号不能超过 32 字")
        private String studentNo;

        @Getter(lombok.AccessLevel.NONE)
        private final Set<String> supplied = new HashSet<>();

        public boolean has(String field) {
            return supplied.contains(field);
        }

        @JsonSetter public void setAvatar(String value) { avatar = value; supplied.add("avatar"); }
        @JsonSetter public void setPhone(String value) { phone = value; supplied.add("phone"); }
        @JsonSetter public void setEmail(String value) { email = value; supplied.add("email"); }
        @JsonSetter public void setCollege(String value) { college = value; supplied.add("college"); }
        @JsonSetter public void setMajor(String value) { major = value; supplied.add("major"); }
        @JsonSetter public void setBio(String value) { bio = value; supplied.add("bio"); }
        @JsonSetter public void setStudentNo(String value) { studentNo = value; supplied.add("studentNo"); }
    }

    public record Password(@NotBlank(message = "请输入原密码") String oldPassword,
                           @NotBlank(message = "请输入新密码")
                           @Size(min = 6, max = 20, message = "新密码须为 6–20 位") String newPassword) {}

    public record Status(@NotNull(message = "请选择状态") Integer status) {}

    public record Audit(@NotNull(message = "请选择审核结果") Integer status,
                        @Size(max = 255, message = "审核原因不能超过 255 字") String auditReason) {}

    public record Category(@NotBlank(message = "请输入分类名称") @Size(max = 32, message = "分类名称不能超过 32 字") String name,
                           @Size(max = 64, message = "图标名称不能超过 64 字") String icon, Integer sort) {}

    public record ClubApplication(
            @NotBlank(message = "请输入社团名称") @Size(max = 64, message = "社团名称不能超过 64 字") String name,
            @NotNull(message = "请选择社团分类") Long categoryId,
            @Size(max = 255, message = "Logo 地址不能超过 255 字") String logo,
            @Size(max = 200, message = "简介不能超过 200 字") String intro,
            String description,
            @Size(max = 500, message = "申请理由不能超过 500 字") String applyReason) {}

    public record ClubProfile(@Size(max = 255, message = "Logo 地址不能超过 255 字") String logo,
                              @Size(max = 255, message = "封面地址不能超过 255 字") String cover,
                              @Size(max = 200, message = "简介不能超过 200 字") String intro,
                              String description, Long categoryId) {}

    public record Join(@Size(max = 500, message = "申请理由不能超过 500 字") String applyReason) {}

    public record Position(@NotBlank(message = "请选择职务") String position) {}

    public record ActivityForm(
            @NotBlank(message = "请输入活动标题") @Size(max = 100, message = "活动标题不能超过 100 字") String title,
            @Size(max = 255, message = "封面地址不能超过 255 字") String cover,
            @Size(max = 200, message = "简介不能超过 200 字") String summary,
            String content,
            @NotBlank(message = "请输入活动地点") @Size(max = 100, message = "活动地点不能超过 100 字") String location,
            @NotNull(message = "请选择活动开始时间") LocalDateTime startTime,
            @NotNull(message = "请选择活动结束时间") LocalDateTime endTime,
            @NotNull(message = "请选择报名开始时间") LocalDateTime signupStart,
            @NotNull(message = "请选择报名结束时间") LocalDateTime signupEnd,
            @Min(value = 0, message = "报名人数上限不能为负数") Integer maxParticipants,
            @Size(max = 255, message = "方案地址不能超过 255 字") String planFileUrl,
            @Size(max = 255, message = "方案文件名不能超过 255 字") String planFileName) {}

    public record Signup(@Size(max = 255, message = "报名备注不能超过 255 字") String remark) {}

    public record Checkin(@NotBlank(message = "请输入签到码")
                          @Pattern(regexp = "[0-9]{6}", message = "签到码须为 6 位数字") String code) {}

    public record CheckinSession(@NotNull(message = "请输入签到时长")
                                 @Min(value = 1, message = "签到时长须为 1–120 分钟")
                                 @Max(value = 120, message = "签到时长须为 1–120 分钟") Integer durationMinutes) {}

    public record Comment(@NotNull(message = "请选择评分") @Min(value = 1, message = "评分须为 1–5")
                          @Max(value = 5, message = "评分须为 1–5") Integer rating,
                          @Size(max = 500, message = "评语不能超过 500 字") String content) {}

    public record Photos(@NotEmpty(message = "请选择照片")
                         List<@NotBlank(message = "照片地址不能为空")
                             @Size(max = 255, message = "照片地址不能超过 255 字") String> urls) {}

    public record Notice(@NotBlank(message = "请输入公告标题") @Size(max = 100, message = "公告标题不能超过 100 字") String title,
                         @NotBlank(message = "请输入公告正文") String content,
                         @Min(value = 0, message = "置顶参数无效") @Max(value = 1, message = "置顶参数无效") Integer isTop) {}
}

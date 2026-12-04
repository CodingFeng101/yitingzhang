package com.club.service.impl;

import com.club.common.PageResult;
import com.club.entity.Message;
import com.club.mapper.MessageMapper;
import com.club.mapper.Sql;
import com.club.service.Queries;
import com.club.util.UserContext;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.club.util.Rules.found;
import static com.club.util.Rules.status;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final MessageMapper messages;
    private final Queries query;

    public PageResult<Map<String, Object>> list(Integer isRead, String type, int pageNum, int pageSize) {
        if (isRead != null) {
            status(isRead, 0, 1);
        }
        return query.page(new Sql("""
                SELECT id, type, title, content, related_id, is_read, create_time
                FROM message WHERE user_id = ?
                """, UserContext.id()).equal("is_read", isRead).equal("type", type)
                .append(" ORDER BY create_time DESC, id DESC"), pageNum, pageSize);
    }

    public long unread() {
        return query.count(new Sql("SELECT COUNT(*) AS count FROM message WHERE user_id = ? AND is_read = 0",
                UserContext.id()));
    }

    public void read(long id) {
        found(query.one(new Sql("SELECT id FROM message WHERE id = ? AND user_id = ?", id, UserContext.id())), "消息");
        query.execute(new Sql("UPDATE message SET is_read = 1 WHERE id = ? AND user_id = ?", id, UserContext.id()));
    }

    public void readAll() {
        query.execute(new Sql("UPDATE message SET is_read = 1 WHERE user_id = ? AND is_read = 0", UserContext.id()));
    }

    public void delete(long id) {
        int deleted = query.execute(new Sql("DELETE FROM message WHERE id = ? AND user_id = ?", id, UserContext.id()));
        found(deleted == 0 ? null : id, "消息");
    }

    public void send(long userId, String type, String title, String content, long relatedId) {
        Message message = new Message();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setRelatedId(relatedId);
        messages.insert(message);
    }

    public void admins(String title, String content, long relatedId) {
        query.execute(new Sql("""
                INSERT INTO message (user_id, type, title, content, related_id)
                SELECT id, 'SYSTEM', ?, ?, ? FROM user WHERE role = 'ADMIN' AND deleted = 0
                """, title, content, relatedId));
    }

    public void activityCancelled(long activityId, String title) {
        query.execute(new Sql("""
                INSERT INTO message (user_id, type, title, content, related_id)
                SELECT user_id, 'ACTIVITY_CANCEL', '活动已取消', ?, activity_id
                FROM activity_signup WHERE activity_id = ?
                """, "“" + title + "”已取消", activityId));
    }
}

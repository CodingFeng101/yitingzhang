package com.club.util;

import com.club.entity.User;

public final class UserContext {
    private static final ThreadLocal<User> CURRENT = new ThreadLocal<>();

    private UserContext() {}

    public static void set(User user) { CURRENT.set(user); }
    public static User get() { return CURRENT.get(); }
    public static long id() { return get().getId(); }
    public static boolean isAdmin() { return "ADMIN".equals(get().getRole()); }
    public static void clear() { CURRENT.remove(); }
}

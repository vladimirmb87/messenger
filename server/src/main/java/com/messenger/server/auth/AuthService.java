package com.messenger.server.auth;

import java.util.HashMap;
import java.util.Map;

public class AuthService {
    private static final Map<String, String> USERS = new HashMap<>();
    
    static {

        USERS.put("admin", "admin123");
        USERS.put("user1", "password1");
        USERS.put("user2", "password2");
        USERS.put("user3", "password3");

    }
    
    public static boolean authenticate(String username, String password) {
        String storedPassword = USERS.get(username);
        return storedPassword != null && storedPassword.equals(password);
    }

}

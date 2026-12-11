package com.teachus.backend.service;

import java.util.Map;

public interface FcmPushGateway {
    boolean sendPush(String fcmToken, String title, String body, Map<String, String> data);
}

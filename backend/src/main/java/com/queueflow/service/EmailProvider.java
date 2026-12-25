package com.queueflow.service;

public interface EmailProvider {
    boolean send(String to, String subject, String body);
    String providerName();
}

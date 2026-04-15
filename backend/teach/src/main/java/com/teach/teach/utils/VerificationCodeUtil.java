package com.teach.teach.utils;

import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class VerificationCodeUtil {
    public static String generateVerificationCode(){
        Random random = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }
}

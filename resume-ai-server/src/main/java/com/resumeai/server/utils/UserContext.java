package com.resumeai.server.utils;

import com.resumeai.common.exception.BusinessException;

public class UserContext {


    private static final ThreadLocal<Long> USER =
            new ThreadLocal<>();


    public static void setUserId(Long id){

        USER.set(id);

    }


    public static Long getUserId(){
        return USER.get();
    }

    public static Long requireUserId() {
        Long userId = USER.get();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        return userId;
    }

    public static void clear(){

        USER.remove();

    }


}

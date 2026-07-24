package com.resumeai.server.service;


import com.resumeai.server.entity.User;


public interface UserService {


    User register(User user);


    User login(String username,String password);


}